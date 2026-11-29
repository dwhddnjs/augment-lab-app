import SwiftUI

/// 드래프트 닫기 계약 (app-shell §3, RN `useCloseDraft`). 칼바람·아이템·커스텀이 같이 쓴다.
/// 드래프트 화면은 `router.closeDraft.openBuild(id)` / `.confirmExit(...)`만 부른다.
/// 회전은 `DraftPresenter.close`가 정지 사진 밑에서 애니메이션 없이 한다 — 도는 모습도 빈 화면도 보이지 않는다.
@MainActor
struct CloseDraft {
    let router: Router

    /// 저장 경로: 빌드 상세를 전환 없이 밑에 깐 뒤 드래프트를 닫는다.
    /// 전환 없이 쌓은 건 이번 한 번뿐이라 이후 스와이프 뒤로가기는 손가락을 따라간다.
    func openBuild(_ id: String) {
        var noAnimation = Transaction()
        noAnimation.disablesAnimations = true
        withTransaction(noAnimation) { router.push(.build(id: id, saved: true)) }
        router.drafts.close()
    }

    /// 나가기 경로: 확인창 → 확인이면 탭으로 닫는다.
    /// `message`: 제목 아래 설명(커스텀의 "담은 증강과 아이템은 저장되지 않습니다." 등). 없으면 제목만.
    func confirmExit(title: String, message: String? = nil, cancel: String, ok: String) {
        router.drafts.confirm(title: title, message: message, cancel: cancel, ok: ok) { [router] in
            router.drafts.close()
        }
    }
}
