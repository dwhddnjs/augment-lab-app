import AugmentCore
import Observation
import SwiftUI
import UIKit

/// 드래프트(칼바람·아이템·커스텀) 가로 풀스크린 표시 (app-shell §1·§3).
///
/// - 챔피언 시트 위에 UIKit으로 띄운다(`fullScreen` + `crossDissolve`). SwiftUI `fullScreenCover`는 페이드가 안 되고,
///   UIKit 풀스크린 전환은 지원 방향이 다른 화면을 띄우거나 닫을 때 회전을 전환과 한 동작으로 처리한다.
/// - 칼바람 → 아이템은 같은 컨트롤러 안에서 위에 쌓는다. 모달을 갈아 끼우면 앞 모달을 닫는 순간 세로로 돌았다가 다시 돈다.
/// - 스와이프로 닫히지 않는다. 닫기는 `CloseDraft`로만 한다.
@MainActor @Observable
final class DraftPresenter {
    /// 맨 위 드래프트 화면의 분석 이름(`/aram`·`/aram-items`·`/custom`). 드래프트가 없으면 nil.
    private(set) var screenName: String?
    /// 칼바람 위에 쌓인 아이템 선택
    private(set) var items: ItemSelectParams?

    /// 표시할 화면에 루트 환경(`appEnvironment(router)`)을 다시 넣을 때 쓴다.
    @ObservationIgnored unowned let router: Router
    @ObservationIgnored private weak var host: DraftHostingController?
    @ObservationIgnored private var closing = false

    /// 칼바람 위에 아이템을 덮는 페이드 (RN 모달 'fade' ≈ UIKit crossDissolve)
    private static let stackFade = Animation.easeInOut(duration: 0.3)

    init(router: Router) { self.router = router }

    /// 챔피언 시트 위에 페이드로 띄운다. 이미 떠 있으면 무시한다(✓ 연타로 두 겹 뜨는 것 방지).
    func start(_ draft: Draft) {
        present(draft, items: nil)
    }

    /// 칼바람 위에 아이템 선택을 쌓는다. 드래프트 없이 들어오면(딥링크) 아이템만 띄운다.
    func pushItems(_ params: ItemSelectParams) {
        guard host != nil else { return present(nil, items: params) }
        guard items == nil else { return }
        withAnimation(Self.stackFade) { items = params }
        screenName = "/aram-items"
    }

    // MARK: CloseDraft가 쓴다

    /// 닫는다: ① 지금 화면의 정지 사진을 위 창에 깔고 ② 그 밑에서 시트·드래프트를 애니메이션 없이 닫고 세로로 돌린 뒤
    /// ③ 사진을 페이드로 걷는다(`DraftCloseCover`). 도는 모습도 빈 화면도 없이 드래프트 → 빌드 상세(홈)로 겹쳐 바뀐다.
    /// - 회전을 닫는 전환에 맡기면 iOS가 창을 90° 돌리는 모습이 보였고, 바탕색으로 덮고 돌리면 검은 화면이 0.6초 보였다.
    /// - 드래프트가 떠 있는 동안(fullScreen) 루트는 창에서 빠져 있다. 그때 돌리면 돌아온 홈의 큰 제목이 본문에 겹쳤다
    ///   → 먼저 닫아 루트를 창에 붙인 뒤 돌린다(닫힘 → `didClose` → `OrientationLock.release`).
    /// - 시트 상태는 닫힘이 끝난 뒤 맞춘다(먼저 바꾸면 SwiftUI가 진행 중인 닫힘을 다시 건드린다).
    func close() {
        // 루트 뷰는 드래프트 밑에서 창에서 빠져 있다 → 창은 장면에서 찾는다
        guard host != nil, !closing, let window = Self.keyWindow(), let root = window.rootViewController else { return }
        closing = true
        DraftCloseCover.show(over: window)
        root.dismiss(animated: false) { [router] in
            var noAnimation = Transaction()
            noAnimation.disablesAnimations = true
            withTransaction(noAnimation) { router.sheet = nil }
        }
    }

    /// 나가기 확인창. 취소하면 아무 일도 없다.
    func confirm(title: String, message: String? = nil, cancel: String, ok: String, onConfirm: @escaping () -> Void) {
        guard let host else { return }
        let alert = UIAlertController(title: title, message: message, preferredStyle: .alert)
        alert.addAction(UIAlertAction(title: cancel, style: .cancel))
        alert.addAction(UIAlertAction(title: ok, style: .destructive) { _ in onConfirm() })
        host.present(alert, animated: true)
    }

    // MARK: 내부

    private func present(_ draft: Draft?, items: ItemSelectParams?) {
        guard host == nil, let root = Self.keyWindow()?.rootViewController else { return }
        var top = root
        while let next = top.presentedViewController, !next.isBeingDismissed { top = next }

        self.items = items
        // UIKit으로 띄워 SwiftUI 환경이 끊긴다 → 루트와 같은 한 벌을 다시 넣는다
        let content = DraftStack(draft: draft, presenter: self).appEnvironment(router)
        let vc = DraftHostingController(rootView: AnyView(content))
        vc.modalPresentationStyle = .fullScreen
        vc.modalTransitionStyle = .crossDissolve
        vc.onDisappear = { [weak self] in self?.didClose() }

        OrientationLock.set(.landscape)
        top.present(vc, animated: true)
        host = vc
        screenName = items != nil ? "/aram-items" : draft?.screenName
    }

    /// 드래프트가 화면에서 사라졌다 — 저장이든 나가기든 세로로 마무리한다(닫기 전에 이미 세로라 보통은 아무 일 없음).
    private func didClose() {
        host = nil
        items = nil
        closing = false
        screenName = nil
        OrientationLock.release()
    }

    private static func keyWindow() -> UIWindow? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let scene = scenes.first { $0.activationState == .foregroundActive } ?? scenes.first
        return scene?.keyWindow
    }
}

private extension Draft {
    var screenName: String {
        switch self {
        case .aram: "/aram"
        case .custom: "/custom"
        }
    }
}

/// 떠 있는 동안 가로(`OrientationLock.mask`). 띄우는 전환이 회전을 함께 한다. 닫을 땐 `DraftPresenter.close`가 돌린다.
private final class DraftHostingController: UIHostingController<AnyView> {
    var onDisappear: (() -> Void)?

    override var supportedInterfaceOrientations: UIInterfaceOrientationMask { OrientationLock.mask }

    // 위에 뜨는 건 확인창뿐이라(이 화면을 가리지 않는다) 사라짐 = 닫힘이다.
    override func viewDidDisappear(_ animated: Bool) {
        super.viewDidDisappear(animated)
        onDisappear?()
    }
}

/// 드래프트 안쪽 스택: 칼바람(또는 커스텀) 위에 아이템 선택이 페이드로 덮인다. 아래 화면은 그대로 살아 있다.
private struct DraftStack: View {
    let draft: Draft?
    let presenter: DraftPresenter

    @Environment(\.palette) private var palette

    var body: some View {
        ZStack {
            switch draft {
            case .aram(let params): layer(AramScreen(params: params))
            case .custom(let championId): layer(CustomScreen(championId: championId))
            case nil: EmptyView()
            }
            if let items = presenter.items {
                layer(ItemSelectScreen(params: items)).transition(.opacity)
            }
        }
    }

    /// RN 스택 화면처럼 배경은 `surface.base`(테마 background)
    private func layer(_ screen: some View) -> some View {
        screen
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(palette.surface.base)
    }
}

/// 드래프트를 닫는 동안 화면을 그대로 붙잡는 정지 사진 — 앱 창 바로 위의 별도 창.
/// 떠 있는 동안 UIKit 애니메이션을 꺼서 밑에서 일어나는 닫힘·회전이 순간에 끝나게 한다(회전 요청 전에 꺼야 창 회전까지 꺼진다).
/// 세로가 되면 사진을 반대로 돌려 화면엔 그대로 보이게 하고, 회전이 끝나면 애니메이션을 켜고 페이드로 걷힌다.
private final class DraftCloseCover: UIViewController {
    private let photo: UIView
    /// 가로 화면을 세로 창에서 같은 자리에 그리는 각 — 가로일 때 화면이 기기 기준으로 돌아 있던 만큼
    private let turn: CGFloat
    /// 걷힐 때까지 창이 이 컨트롤러를 붙잡고, 컨트롤러가 창을 붙잡는다(걷히면 끊는다)
    private var window: UIWindow?

    static func show(over source: UIWindow) {
        guard let scene = source.windowScene, let photo = source.snapshotView(afterScreenUpdates: false) else { return }
        let cover = DraftCloseCover(photo: photo, turn: scene.interfaceOrientation == .landscapeLeft ? -.pi / 2 : .pi / 2)
        let window = UIWindow(windowScene: scene)
        window.windowLevel = UIWindow.Level(source.windowLevel.rawValue + 1)
        window.rootViewController = cover
        window.isHidden = false
        cover.window = window
        UIView.setAnimationsEnabled(false)
        // ponytail: 회전 소식이 안 오면 1초 뒤 그냥 걷는다(사진에 갇히지 않게, 애니메이션도 다시 켠다)
        DispatchQueue.main.asyncAfter(deadline: .now() + 1) { [weak cover] in cover?.fadeOut() }
    }

    private init(photo: UIView, turn: CGFloat) {
        self.photo = photo
        self.turn = turn
        super.init(nibName: nil, bundle: nil)
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }

    override func loadView() {
        view = UIView()
        view.addSubview(photo)
    }

    override var prefersStatusBarHidden: Bool { true }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        let turned = (view.bounds.width > view.bounds.height) != (photo.bounds.width > photo.bounds.height)
        photo.transform = turned ? CGAffineTransform(rotationAngle: turn) : .identity
        photo.center = CGPoint(x: view.bounds.midX, y: view.bounds.midY)
    }

    override func viewWillTransition(to size: CGSize, with coordinator: any UIViewControllerTransitionCoordinator) {
        super.viewWillTransition(to: size, with: coordinator)
        coordinator.animate(alongsideTransition: nil) { [weak self] _ in self?.fadeOut() }
    }

    private func fadeOut() {
        guard let window else { return }
        self.window = nil
        UIView.setAnimationsEnabled(true)
        UIView.animate(withDuration: 0.3, delay: 0, options: .curveEaseInOut) {
            window.alpha = 0
        } completion: { _ in
            window.isHidden = true
            window.rootViewController = nil
        }
    }
}
