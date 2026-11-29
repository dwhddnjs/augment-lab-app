package com.augmentlab.app.draft

import androidx.compose.runtime.Composable
import com.augmentlab.app.shell.Draft
import com.augmentlab.app.shell.ItemSelectParams
import com.augmentlab.app.shell.Router

// 스텁 — A-06b가 넘겨받는다. 시그니처는 셸(A-06a)과의 계약이라 바꾸면 Router도 같이 본다.

/**
 * 가로 풀스크린 드래프트(칼바람 → 아이템 / 커스텀)를 띄우고 닫는다.
 * 셸이 루트 맨 위(시트·오버레이 위)에 [Content]를 그린다. 드래프트의 시스템 뒤로가기도 여기서 받는다.
 */
class DraftPresenter(private val router: Router) {
    fun start(draft: Draft) {}

    fun pushItems(params: ItemSelectParams) {}

    /** 드래프트 전체를 닫고 세로로 돌린다. 모든 닫기 경로가 여길 지난다(android-mapping §7). */
    fun close() {}

    /** 나가기 확인창. 확인이면 `onConfirm`. */
    fun confirm(title: String, message: String? = null, cancel: String, ok: String, onConfirm: () -> Unit) {}

    /** 맨 위 드래프트의 분석 이름(`/aram`·`/aram-items`·`/custom`). 없으면 null. 셸이 읽는다. */
    val screenName: String? get() = null

    @Composable
    fun Content() {}
}
