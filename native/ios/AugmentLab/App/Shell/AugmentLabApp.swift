import AugmentCore
import SwiftUI
import UIKit

@main
struct AugmentLabApp: App {
    /// 방향 잠금 창구 (I-06b)
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase
    @State private var settings: AppSettings
    @State private var router: Router
    @State private var account: AccountStore
    @State private var sync: SyncService
    private let updater = DataUpdater()

    init() {
        Analytics.start()
        let settings = AppSettings(store: UserDefaultsStore())
        // 이관(I-04c) → 설정 다시 읽기 → 프리웜. 설정을 화면이 읽기 전에 끝난다.
        Boot.start(settings: settings)
        Self.styleNavigationBars()
        let gameData: GameDataStore
        do {
            // 받아 둔 데이터 릴리스(I-73)가 있으면 그것, 없으면 번들
            gameData = try GameDataStore(locale: settings.locale) { try DataRelease.load(locale: $0) ?? GameData.bundled(locale: $0) }
        } catch {
            // 번들 JSON이 깨졌다 = 빌드가 잘못됐다. 데이터 없이 띄울 화면이 없다.
            fatalError("번들 게임 데이터를 읽지 못함: \(error)")
        }
        let builds = BuildStore()
        let account = AccountStore()
        let sync = SyncService(account: account, builds: builds)
        _settings = State(initialValue: settings)
        _router = State(initialValue: Router(settings: settings, gameData: gameData, builds: builds))
        _account = State(initialValue: account)
        _sync = State(initialValue: sync)
        updater.start()
        sync.start()
        #if DEBUG
        Route.selfCheck()
        #endif
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .appEnvironment(router)
                .appSettings(settings)
                .environment(account)
                .environment(sync)
                // 데이터(챔피언·증강·아이템 이름)는 로케일을 따라 다시 읽는다
                .onChange(of: settings.locale) { _, locale in router.gameData.setLocale(locale) }
        }
        // 체류시간에서 백그라운드 시간을 뺀다 (§7 screen_left)
        .onChange(of: scenePhase) { _, phase in
            switch phase {
            case .background:
                Analytics.appDidEnterBackground()
                sync.onBackground()
            case .active:
                Analytics.appDidBecomeActive()
                sync.onForeground()
                updater.onForeground()
            default: break
            }
        }
    }

    /// RN 스택 헤더 옵션(`stack-screen-options.ts` + 테마 card 색) 그대로: 배경 `surface.base`, 그림자 없음, 제목 `text.primary`.
    /// tint(accent)는 SwiftUI `.tint`가 맡는다. 테마를 바꾸면 창 스타일이 바뀌어 동적 색이 따라온다.
    private static func styleNavigationBars() {
        func dynamic(_ pick: @escaping (Palette) -> Color) -> UIColor {
            UIColor { UIColor(pick($0.userInterfaceStyle == .dark ? .dark : .light)) }
        }
        let title: [NSAttributedString.Key: Any] = [.foregroundColor: dynamic { $0.text.primary }]

        let standard = UINavigationBarAppearance()
        if #available(iOS 26, *) {
            // 26+는 막대를 칠하지 않는다 — 시스템 스크롤 가장자리 효과(아래로 옅어지는 블러)가 혼자 맡는다.
            // 불투명 바탕을 깔면 바 높이만큼 본문이 통째로 가려지고, 그 아래로 가장자리 블러 띠가 한 겹 더 붙었다.
            standard.configureWithTransparentBackground()
        } else {
            standard.configureWithOpaqueBackground()
            standard.backgroundColor = dynamic { $0.surface.base }
            standard.shadowColor = .clear
        }
        standard.titleTextAttributes = title
        standard.largeTitleTextAttributes = title

        // 큰 제목이 펼쳐진 맨 위에서는 투명(화면 배경 surface.base가 비친다)
        let edge = UINavigationBarAppearance()
        edge.configureWithTransparentBackground()
        edge.titleTextAttributes = title
        edge.largeTitleTextAttributes = title

        let bar = UINavigationBar.appearance()
        bar.standardAppearance = standard
        bar.compactAppearance = standard
        bar.scrollEdgeAppearance = edge
        bar.compactScrollEdgeAppearance = edge
    }
}
