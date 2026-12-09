package com.augmentlab.app.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.augmentlab.app.draft.CloseDraft
import com.augmentlab.app.draft.DraftPresenter
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.GameDataStore
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.infra.account.AuthCallback

/** 탭 스택 한 칸. `key`는 화면 상태 보존용 고유 번호, `animated = false`면 push 전환 없이 나타난다(CloseDraft.openBuild). */
data class StackEntry(val route: StackRoute, val animated: Boolean, val key: Long)

/**
 * 화면 이동의 유일한 입구 (app-shell §3). 루트에서 하나 만들어 [LocalRouter]로 넘긴다. 메인 스레드 전용.
 *
 *     val router = LocalRouter.current
 *     router.push(StackRoute.Build(build.id))
 *     router.presentChampionSelect(LaunchMode.Aram, HeadlinerId.Kda)
 */
class Router(val settings: AppSettings, val gameData: GameDataStore, val builds: BuildStore) {
    var tab by mutableStateOf(AppTab.Home)
        private set
    var sheet by mutableStateOf<Sheet?>(null)
        private set
    var modeSelectShown by mutableStateOf(false)
        private set

    /** 탭마다 자기 스택 */
    private val stacks = AppTab.entries.associateWith { mutableStateListOf<StackEntry>() }
    private var nextKey = 0L

    val drafts by lazy { DraftPresenter(this) }

    /** 로그인 딥링크를 받을 곳 — MainActivity가 계정 저장소로 잇는다 */
    var onAuthCallback: (AuthCallback) -> Unit = {}

    fun entries(tab: AppTab): List<StackEntry> = stacks.getValue(tab)

    /** 현재 탭 스택에 쌓는다. */
    fun push(route: StackRoute, animated: Boolean = true) {
        stacks.getValue(tab).add(StackEntry(route, animated, nextKey++))
    }

    /** 모드 선택 오버레이에서 부르면 오버레이를 걷고 시트를 띄운다(RN `router.replace`). */
    fun presentChampionSelect(mode: LaunchMode, headliner: HeadlinerId? = null) {
        modeSelectShown = false
        sheet = Sheet.ChampionSelect(mode, headliner)
    }

    fun presentTierlistChampion(key: String) {
        sheet = Sheet.TierlistChampion(key)
    }

    fun showModeSelect() {
        modeSelectShown = true
    }

    /** 챔피언 시트 위에 가로 풀스크린으로 띄운다. */
    fun startDraft(draft: Draft) = drafts.start(draft)

    /** 칼바람 위에 쌓는다 — 갈아 끼우면 회전이 뒤집힌다. */
    fun pushItems(params: ItemSelectParams) = drafts.pushItems(params)

    fun selectTab(tab: AppTab) {
        this.tab = tab
    }

    /** 시트를 닫는다(아래로 스와이프·바깥 탭도 여기로 온다). */
    fun dismissSheet() {
        sheet = null
    }

    /** 맨 위 하나를 닫는다: 오버레이 → 시트 → 현재 탭 스택. 드래프트는 `closeDraft`로만 닫는다. 닫은 게 없으면 false. */
    fun back(): Boolean {
        val stack = stacks.getValue(tab)
        when {
            modeSelectShown -> modeSelectShown = false
            sheet != null -> sheet = null
            stack.isNotEmpty() -> stack.removeAt(stack.lastIndex)
            else -> return false
        }
        return true
    }

    /** 시스템 뒤로가기(android-mapping §6): [back] → 홈이 아닌 탭 루트면 홈 탭으로 → 홈 루트면 앱 종료(기본 동작). */
    internal val handlesSystemBack get() = modeSelectShown || sheet != null || stacks.getValue(tab).isNotEmpty() || tab != AppTab.Home

    internal fun systemBack() {
        if (!back()) selectTab(AppTab.Home)
    }

    /** 드래프트 닫기 계약 — 저장(`openBuild`)·나가기(`confirmExit`) */
    val closeDraft get() = CloseDraft(this)

    /**
     * 딥링크 실행. 탭 화면(`builds`·`data`)은 그 탭으로 가서 연다.
     * 티어리스트 챔피언 모달은 티어리스트 탭 위에 띄운다 — 콜드 스타트로 열고 닫으면 티어리스트가 보인다(§2).
     */
    fun open(route: Route) {
        when (route) {
            is Route.Tab -> selectTab(route.tab)
            is Route.Push -> when (route.route) {
                StackRoute.Builds -> replaceStack(AppTab.Home, route.route)
                StackRoute.Data -> replaceStack(AppTab.MyPage, route.route)
                is StackRoute.Build -> push(route.route)
            }
            is Route.ShowSheet -> {
                if (route.sheet is Sheet.TierlistChampion) tab = AppTab.Tierlist
                sheet = route.sheet
            }
            Route.ModeSelect -> showModeSelect()
            is Route.StartDraft -> startDraft(route.draft)
            is Route.Items -> pushItems(route.params)
            // 로그인은 마이페이지에서 시작한다 — 돌아오면 그 탭
            is Route.Auth -> {
                selectTab(AppTab.MyPage)
                onAuthCallback(route.callback)
            }
        }
    }

    private fun replaceStack(tab: AppTab, route: StackRoute) {
        this.tab = tab
        stacks.getValue(tab).run {
            clear()
            add(StackEntry(route, animated = false, key = nextKey++))
        }
    }

    /** 지금 보이는 화면의 분석 이름 (§7). 바뀔 때마다 셸이 `Analytics.trackScreen`을 부른다. 우선순위: 드래프트 → 모드 선택 → 시트 → 탭 스택 맨 위. */
    val screenName: String
        get() = drafts.screenName
            ?: if (modeSelectShown) "/mode-select" else sheet?.screenName ?: (entries(tab).lastOrNull()?.route?.screenName ?: tab.screenName)

    /** 빌드 상세는 탭바를 덮는다. */
    val hidesTabBar get() = entries(tab).lastOrNull()?.route is StackRoute.Build
}

val LocalRouter = staticCompositionLocalOf<Router> { error("AppRoot 안에서만 쓴다") }

/** 현재 로케일 게임 데이터. 로케일이 바뀌면 새 값이 들어온다. */
val LocalGameData = staticCompositionLocalOf<GameData> { error("AppRoot 안에서만 쓴다") }

val LocalBuildStore = staticCompositionLocalOf<BuildStore> { error("AppRoot 안에서만 쓴다") }
