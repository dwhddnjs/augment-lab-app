package com.augmentlab.app.draft

import com.augmentlab.app.shell.Router
import com.augmentlab.app.shell.StackRoute

/**
 * 드래프트 닫기 계약 (app-shell §3, RN `useCloseDraft`). 칼바람·아이템·커스텀이 같이 쓴다.
 * 드래프트 화면은 `router.closeDraft.openBuild(id)` / `.confirmExit(...)`만 부른다. 회전은 [DraftPresenter.close]가 맡는다.
 */
class CloseDraft(private val router: Router) {
    /**
     * 저장 경로: 빌드 상세를 전환 없이 밑에(현재 탭 스택) 깐 뒤 드래프트를 닫는다 → 세로 빌드 상세로 **한 번만** 돈다.
     * 전환 없이 쌓은 건 이번 한 번뿐이라 이후 뒤로가기는 평소처럼 슬라이드한다.
     */
    fun openBuild(id: String) {
        router.push(StackRoute.Build(id, saved = true), animated = false)
        router.drafts.close()
    }

    /**
     * 나가기 경로: 확인창 → 확인이면 탭으로 닫는다(회전 crossfade가 페이드를 겸한다).
     * `message`: 제목 아래 설명(커스텀의 "담은 증강과 아이템은 저장되지 않습니다." 등). 없으면 제목만.
     * 드래프트 화면의 시스템 뒤로가기도 이걸 부른다: `BackHandler { router.closeDraft.confirmExit(…) }`
     */
    fun confirmExit(title: String, message: String? = null, cancel: String, ok: String) {
        router.drafts.confirm(title, message, cancel, ok) { router.drafts.close() }
    }
}
