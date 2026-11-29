import UIKit

/// iOS 26 탭바의 `+`(search 역할 탭)를 UIKit 선택 단계에서 거절하고 모드 선택만 연다.
///
/// SwiftUI 선택 바인딩에서 거절하면 이미 선택이 일어난 뒤라 SwiftUI 탭 코디네이터가 `+`가 선택된 줄로 남는다.
/// 그러면 현재 탭의 내비게이션 경로가 라우터에 반영되지 않아, 빌드 상세에서 뒤로 가도 라우터엔 상세가 남고
/// 탭바가 돌아오지 않았다(실제 탭을 한 번 고르면 풀렸다). 원래 delegate(SwiftUI 코디네이터) 앞에 끼워 나머지는 그대로 넘긴다.
final class PlusTabGuard: NSObject, UITabBarControllerDelegate {
    /// delegate는 weak — 여기서 붙잡는다
    private static var current: PlusTabGuard?
    private weak var original: (any UITabBarControllerDelegate)?
    private let onPlus: () -> Void

    private init(original: (any UITabBarControllerDelegate)?, onPlus: @escaping () -> Void) {
        self.original = original
        self.onPlus = onPlus
    }

    /// 루트 TabView가 뜬 뒤 부른다. 이미 끼워져 있으면 그대로 둔다.
    @MainActor static func install(onPlus: @escaping () -> Void) {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        guard let tabs = tabBarController(in: scenes.first?.keyWindow?.rootViewController),
              !(tabs.delegate is PlusTabGuard) else { return }
        let guardian = PlusTabGuard(original: tabs.delegate, onPlus: onPlus)
        current = guardian
        tabs.delegate = guardian
    }

    private static func tabBarController(in vc: UIViewController?) -> UITabBarController? {
        guard let vc else { return nil }
        if let tabs = vc as? UITabBarController { return tabs }
        return vc.children.lazy.compactMap { tabBarController(in: $0) }.first
    }

    func tabBarController(_ tabBarController: UITabBarController, shouldSelect viewController: UIViewController) -> Bool {
        guard viewController !== tabBarController.viewControllers?.last else {
            onPlus()
            return false
        }
        return original?.tabBarController?(tabBarController, shouldSelect: viewController) ?? true
    }

    override func responds(to aSelector: Selector!) -> Bool {
        super.responds(to: aSelector) || original?.responds(to: aSelector) == true
    }

    override func forwardingTarget(for aSelector: Selector!) -> Any? {
        original?.responds(to: aSelector) == true ? original : super.forwardingTarget(for: aSelector)
    }
}
