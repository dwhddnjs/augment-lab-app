package com.augmentlab.app.shell

import com.augmentlab.core.data.Augment
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.storage.BuildHeadliner
import com.augmentlab.core.storage.GameMode
import com.augmentlab.infra.account.AuthCallback
import java.net.URLDecoder
import kotlinx.serialization.json.Json

// 라우트 계약 (app-shell §1·§2). 피처는 이 타입으로 Router를 부르고, 서로의 화면을 모른다.

/** 하단 탭. `+`는 탭이 아니라 버튼이다(누르면 모드 선택 오버레이). */
enum class AppTab(
    /** 분석 화면 이름 (§7, RN 라우트 문자열 그대로) */
    val screenName: String,
) {
    Home("/(tabs)/(home)"),
    Tierlist("/(tabs)/(tierlist)"),
    MyPage("/(tabs)/(mypage)"),
}

/**
 * 탭 스택에 push 하는 화면.
 * 빌드 상세는 RN에선 루트 스택(탭바를 덮음)이지만, 여기선 현재 탭 스택에 쌓고 탭바를 숨긴다 — 탭 상태가 그대로 남는 같은 결과.
 */
sealed interface StackRoute {
    val screenName: String

    data object Builds : StackRoute { override val screenName = "/(tabs)/(home)/builds" }
    data class Build(val id: String, val saved: Boolean = false) : StackRoute { override val screenName = "/build/[id]" }
    data object Data : StackRoute { override val screenName = "/(tabs)/(mypage)/data" }
}

/** `+` 오버레이가 띄우는 진입점(RN `LaunchMode`). 저장 모드(`GameMode`)가 아니라 목적지 화면이다. */
enum class LaunchMode(val id: String) {
    Aram("aram"),
    Custom("custom");

    companion object {
        /** 모르는 값은 칼바람 (RN `parseLaunchMode`) */
        fun of(param: String?) = entries.firstOrNull { it.id == param } ?: Aram
    }
}

data class AramParams(
    val championId: String,
    val mode: GameMode = GameMode.Aram,
    /** 홈 시작 카드에서 고른 헤드라이너. null이면 판마다 무작위. */
    val headliner: HeadlinerId? = null,
)

data class ItemSelectParams(
    /** `transmuted` 포함 */
    val picked: List<Augment>,
    val headliner: BuildHeadliner?,
    val championId: String,
    val mode: GameMode = GameMode.Aram,
)

/** 가로 풀스크린 드래프트 (DraftPresenter가 띄운다) */
sealed interface Draft {
    data class Aram(val params: AramParams) : Draft
    /** 모르는 ID면 champion = null 상태로 연다(유효한 상태) */
    data class Custom(val championId: String) : Draft
}

/** 시트는 한 번에 하나. 같은 종류를 다시 띄워도 두 겹 쌓이지 않는다(RN `dangerouslySingular`). */
sealed interface Sheet {
    val screenName: String

    data class ChampionSelect(val mode: LaunchMode, val headliner: HeadlinerId? = null) : Sheet {
        override val screenName = "/select-champion-modal"
    }

    /** 챔피언 **숫자 key**(id 아님) */
    data class TierlistChampion(val key: String) : Sheet {
        override val screenName = "/tierlist-champion-modal"
    }
}

/** 전 라우트 — 딥링크(`augmentlab://`) 한 개가 이것 하나로 풀린다. `Router.open`이 실행한다. */
sealed interface Route {
    data class Tab(val tab: AppTab) : Route
    data class Push(val route: StackRoute) : Route
    data class ShowSheet(val sheet: Sheet) : Route
    data object ModeSelect : Route
    data class StartDraft(val draft: Draft) : Route
    data class Items(val params: ItemSelectParams) : Route
    /** 구글 로그인에서 돌아옴 `augmentlab://auth?ticket=…|error=…` — 계정 저장소로 넘긴다(A-71이 교환) */
    data class Auth(val callback: AuthCallback) : Route

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * RN 경로 그대로 — 경로가 곧 화면이다(Expo Router처럼 `(tabs)` 같은 그룹은 건너뛴다).
         * 모르는 경로면 null. 파라미터가 깨지면 RN과 같은 폴백(picked → [], headliner → null, mode → aram).
         * `java.net.URI`는 `(tabs)`·인코딩 안 된 JSON을 거부해서 직접 자른다.
         */
        fun parse(url: String): Route? {
            val sep = url.indexOf("://")
            if (sep < 0 || url.substring(0, sep).lowercase() !in setOf("augmentlab", "com.augmentlab")) return null
            val rest = url.substring(sep + 3).substringBefore('#')
            // `augmentlab://build/abc`는 host가 첫 칸이다. `augmentlab:///build/abc`도 받는다.
            val path = rest.substringBefore('?').split('/').map(::decode)
                .filter { it.isNotEmpty() && !(it.startsWith("(") && it.endsWith(")")) }
            val q = mutableMapOf<String, String>()
            if ('?' in rest) for (pair in rest.substringAfter('?').split('&')) {
                if (pair.isEmpty()) continue
                q.putIfAbsent(decode(pair.substringBefore('=')), decode(pair.substringAfter('=', "")))
            }
            val mode = GameMode.of(q["mode"]) ?: GameMode.Aram
            val headliner = HeadlinerId.of(q["headliner"])

            return when (path.firstOrNull().orEmpty() to path.size) {
                "" to 0 -> Tab(AppTab.Home)
                "builds" to 1 -> Push(StackRoute.Builds)
                "data" to 1 -> Push(StackRoute.Data)
                "build" to 2 -> Push(StackRoute.Build(path[1], saved = q["saved"] == "1"))
                "mode-select" to 1 -> ModeSelect
                "select-champion-modal" to 1 -> ShowSheet(Sheet.ChampionSelect(LaunchMode.of(q["mode"]), headliner))
                "tierlist-champion-modal" to 1 -> q["key"]?.takeIf { it.isNotEmpty() }?.let { ShowSheet(Sheet.TierlistChampion(it)) }
                "aram" to 1 -> StartDraft(Draft.Aram(AramParams(q["championId"].orEmpty(), mode, headliner)))
                "custom" to 1 -> StartDraft(Draft.Custom(q["championId"].orEmpty()))
                "auth" to 1 -> AuthCallback(q["ticket"]?.takeIf { it.isNotEmpty() }, q["error"]?.takeIf { it.isNotEmpty() })
                    .takeIf { it.ticket != null || it.error != null }?.let(::Auth)
                "aram-items" to 1 -> Items(
                    ItemSelectParams(
                        picked = q["picked"]?.let { runCatching { json.decodeFromString<List<Augment>>(it) }.getOrNull() }.orEmpty(),
                        headliner = BuildHeadliner.parse(q["headliner"]?.let { runCatching { json.parseToJsonElement(it) }.getOrNull() }),
                        championId = q["championId"].orEmpty(),
                        mode = mode,
                    ),
                )
                else -> null
            }
        }

        /** 깨진 퍼센트 인코딩이면 원문 그대로 */
        private fun decode(s: String) = runCatching { URLDecoder.decode(s, Charsets.UTF_8) }.getOrDefault(s)
    }
}
