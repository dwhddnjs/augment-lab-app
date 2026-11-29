package com.augmentlab.app.draft

import com.augmentlab.app.shell.Router
import com.augmentlab.app.shell.StackRoute

// 스텁 — A-06b가 넘겨받는다.

/**
 * 드래프트 닫기 계약 (app-shell §3, RN `useCloseDraft`). 칼바람·아이템·커스텀이 같이 쓴다.
 * 드래프트 화면은 `router.closeDraft.openBuild(id)` / `.confirmExit(...)`만 부른다.
 */
class CloseDraft(private val router: Router) {
    /** 저장 경로: 빌드 상세를 전환 없이 밑에 깐 뒤 드래프트를 닫는다. 이후 뒤로가기는 평소처럼 움직인다. */
    fun openBuild(id: String) {
        router.push(StackRoute.Build(id, saved = true), animated = false)
        router.drafts.close()
    }

    /** 나가기 경로: 확인창 → 확인이면 탭으로 닫는다. `message`: 제목 아래 설명. 없으면 제목만. */
    fun confirmExit(title: String, message: String? = null, cancel: String, ok: String) {
        router.drafts.confirm(title, message, cancel, ok) { router.drafts.close() }
    }
}
