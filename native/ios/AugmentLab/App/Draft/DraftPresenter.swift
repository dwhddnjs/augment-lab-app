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
    /// 닫는 중 — 드래프트를 바탕색으로 덮었다(회전이 보이지 않게)
    private(set) var covered = false

    /// 칼바람 위에 아이템을 덮는 페이드 (RN 모달 'fade' ≈ UIKit crossDissolve)
    private static let stackFade = Animation.easeInOut(duration: 0.3)
    /// 닫기 전 드래프트를 덮는 페이드
    private static let coverFade = Animation.easeIn(duration: 0.2)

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

    /// 닫는다: ① 드래프트를 바탕색으로 덮고 ② 덮인 채 애니메이션 없이 세로로 돌리고 ③ 페이드로 닫는다.
    /// 예전엔 회전을 닫는 전환에 맡겨 iOS가 창을 90° 돌리는 모습이 보였고(세로 홈·빌드 상세가 돌아 들어옴),
    /// 그 회전에 탭바가 다시 배치되며 깜빡였다. 이제 닫는 전환엔 방향 변화가 없다.
    func close() {
        guard let host, !covered, let root = Self.rootViewController() else { return }
        withAnimation(Self.coverFade) { covered = true } completion: { [weak self] in
            host.rotateToPortrait { self?.dismissAll(root) }
        }
    }

    /// 시트·드래프트를 한 묶음으로 닫는다 — 루트에서 닫아 그 사이 시트가 비치지 않게 한다.
    /// SwiftUI가 들고 있는 시트 상태는 닫힘이 끝난 뒤 맞춘다(먼저 바꾸면 SwiftUI가 진행 중인 닫힘을 다시 건드린다).
    private func dismissAll(_ root: UIViewController) {
        root.dismiss(animated: true) { [router] in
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
        guard host == nil, let root = Self.rootViewController() else { return }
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
        covered = false
        screenName = nil
        OrientationLock.release()
    }

    private static func rootViewController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let scene = scenes.first { $0.activationState == .foregroundActive } ?? scenes.first
        return scene?.keyWindow?.rootViewController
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

/// 떠 있는 동안 가로(`OrientationLock.mask`). 띄우는 전환이 회전을 함께 하고, 닫기 전엔 `rotateToPortrait`로 직접 돈다.
private final class DraftHostingController: UIHostingController<AnyView> {
    var onDisappear: (() -> Void)?
    /// 애니메이션 없는 세로 회전이 끝나면 부른다(한 번)
    private var onRotated: (() -> Void)?

    override var supportedInterfaceOrientations: UIInterfaceOrientationMask { OrientationLock.mask }

    /// 덮인 상태에서 세로로 돈다. 회전 애니메이션은 끈다 — 덮개 뒤라 보이지 않아도 창이 도는 모서리는 보인다.
    func rotateToPortrait(then done: @escaping () -> Void) {
        OrientationLock.set(.portrait)
        guard let scene = view.window?.windowScene, view.bounds.width > view.bounds.height else { return done() }
        onRotated = done
        setNeedsUpdateOfSupportedInterfaceOrientations()
        scene.requestGeometryUpdate(.iOS(interfaceOrientations: .portrait)) { _ in
            DispatchQueue.main.async { [weak self] in self?.finishRotation() }
        }
        // ponytail: 회전 소식이 안 오면 1초 뒤 그냥 닫는다(덮개에 갇히지 않게)
        DispatchQueue.main.asyncAfter(deadline: .now() + 1) { [weak self] in self?.finishRotation() }
    }

    override func viewWillTransition(to size: CGSize, with coordinator: any UIViewControllerTransitionCoordinator) {
        guard onRotated != nil else { return super.viewWillTransition(to: size, with: coordinator) }
        UIView.setAnimationsEnabled(false)
        super.viewWillTransition(to: size, with: coordinator)
        coordinator.animate(alongsideTransition: nil) { [weak self] _ in
            UIView.setAnimationsEnabled(true)
            self?.finishRotation()
        }
    }

    private func finishRotation() {
        guard let done = onRotated else { return }
        onRotated = nil
        done()
    }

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
            if presenter.covered {
                palette.surface.base.ignoresSafeArea().transition(.opacity)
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
