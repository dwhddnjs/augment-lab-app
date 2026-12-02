package com.augmentlab.app.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.augmentlab.app.boot.BootOverlay
import com.augmentlab.core.settings.L10n
import com.augmentlab.feature.builddetail.BuildDetailScreen
import com.augmentlab.feature.buildlist.BuildListScreen
import com.augmentlab.feature.datamanage.DataManageScreen
import com.augmentlab.feature.home.HomeScreen
import com.augmentlab.feature.launch.ChampionSelectScreen
import com.augmentlab.feature.launch.ModeSelectOverlay
import com.augmentlab.feature.mypage.MyPageScreen
import com.augmentlab.feature.tierlist.champion.TierlistChampionScreen
import com.augmentlab.feature.tierlist.list.TierlistScreen
import com.augmentlab.infra.analytics.Analytics
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText

private val L = L10n(
    ko = mapOf("tierlist" to "티어리스트", "mypage" to "마이페이지", "homeTitle" to "증강 연구소", "builds" to "내 빌드", "data" to "데이터 관리", "back" to "뒤로"),
    en = mapOf("tierlist" to "Tier List", "mypage" to "My Page", "homeTitle" to "Augment Lab", "builds" to "My Builds", "data" to "Manage Data", "back" to "Back"),
)

/** 탭·탭별 스택·시트·모드 선택 오버레이·드래프트·부팅 레이어 (app-shell §1·§4). `ProvideAppSettings` 안에서 부른다. */
@Composable
fun AppRoot(router: Router) {
    // 가장 먼저 등록한다 — 뒤에 그려지는 드래프트(A-06b)의 BackHandler가 이것보다 먼저 받는다.
    BackHandler(enabled = router.handlesSystemBack) { router.systemBack() }
    LaunchedEffect(router) { snapshotFlow { router.screenName }.collect(Analytics::trackScreen) }

    val gameData by router.gameData.data.collectAsState()
    CompositionLocalProvider(LocalRouter provides router, LocalGameData provides gameData, LocalBuildStore provides router.builds) {
        ShellTheme {
            Box(Modifier.fillMaxSize().background(LocalPalette.current.surface.base)) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) { TabStacks(router) }
                    // 빌드 상세는 탭바를 덮는다 — 빠지면 화면이 바닥까지 내려간다(인셋은 화면 몫)
                    if (!router.hidesTabBar) CustomTabBar(router)
                }
                // §3.3 배경 FadeIn 150ms
                AnimatedVisibility(router.modeSelectShown, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) { ModeSelectOverlay() }
                router.sheet?.let { SheetHost(it, router) }
                router.drafts.Content()
                BootOverlay()
            }
        }
    }
}

/**
 * Material 컴포넌트(앱바·시트·AlertDialog·Switch…)가 팔레트 색을 쓰게 한다.
 * MaterialTheme는 `Text` 기본 스타일을 `bodyLarge`로 덮으므로 bodyLarge를 RN body(16/24/500)로 둔다.
 */
@Composable
private fun ShellTheme(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val base = if (p.isDark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = p.accent.default, onPrimary = p.accent.onAccent,
            background = p.surface.base, onBackground = p.text.primary,
            surface = p.surface.base, onSurface = p.text.primary, onSurfaceVariant = p.text.secondary,
            surfaceContainerLow = p.surface.base, surfaceContainerHigh = p.surface.raised,
            outline = p.border.default, outlineVariant = p.border.subtle, error = p.status.danger,
        ),
        // 큰 제목 = title 32/40/700, 접힌 제목·일반 제목 = 17/22/600(빌드 상세 헤더와 같은 크기)
        typography = Typography(bodyLarge = rnText(), headlineMedium = rnText(TypeStyle.Title), titleLarge = rnText(17f, 22f, FontWeight.SemiBold)),
        content = content,
    )
}

// MARK: 탭·스택

/** 지금 탭의 스택 맨 위만 그린다. 탭을 오가도 화면 상태(스크롤 등)는 [rememberSaveableStateHolder]가 들고 있다. */
@Composable
private fun TabStacks(router: Router) {
    val holder = rememberSaveableStateHolder()
    val tab = router.tab
    key(tab) {
        val entries = router.entries(tab)
        AnimatedContent(
            targetState = entries.lastOrNull(),
            contentKey = { it?.key ?: -1L },
            transitionSpec = {
                // key는 push할 때마다 커진다 → 더 큰 key로 가면 push, 작은 key(또는 루트)로 가면 pop
                val push = (targetState?.key ?: -1L) > (initialState?.key ?: -1L)
                when {
                    push && targetState?.animated == false -> EnterTransition.None togetherWith ExitTransition.None
                    push -> slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
                    else -> (slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }).apply { targetContentZIndex = -1f }
                }
            },
            label = "stack",
        ) { entry ->
            holder.SaveableStateProvider(entry?.key ?: "root-${tab.name}") { StackScreen(entry?.route, tab, router) }
        }
    }
}

@Composable
private fun StackScreen(route: StackRoute?, tab: AppTab, router: Router) {
    val t = L.t()
    val back = { router.back(); Unit }
    when (route) {
        null -> when (tab) {
            AppTab.Home -> ShellHeader(t("homeTitle"), large = true) { HomeScreen() }
            AppTab.Tierlist -> ShellHeader(t("tierlist"), large = true) { TierlistScreen() }
            AppTab.MyPage -> ShellHeader(t("mypage"), large = true) { MyPageScreen() }
        }
        StackRoute.Builds -> ShellHeader(t("builds"), large = true, onBack = back) { BuildListScreen() }
        // 투명 헤더·휴지통·제목 페이드는 화면(A-22) 몫. 셸은 헤더를 그리지 않는다.
        is StackRoute.Build -> BuildDetailScreen(route.id, route.saved)
        StackRoute.Data -> ShellHeader(t("data"), large = false, onBack = back) { DataManageScreen() }
    }
}

/**
 * RN 스택 헤더(`stack-screen-options.ts` + 테마 card 색): 배경 `surface.base`, 그림자 없음(스크롤해도 색이 안 바뀜),
 * 제목 `text.primary`, 뒤로는 화살표만(tint accent). 큰 제목은 본문 스크롤을 따라 접힌다(nestedScroll).
 */
/** iOS 스택 헤더 제목 17/22 semibold (RN 기본 headerTitleStyle) */
private const val NAV_TITLE = 17f
private const val NAV_TITLE_LINE = 22f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShellHeader(title: String, large: Boolean, onBack: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val backLabel = L.t()("back")
    val behavior = if (large) TopAppBarDefaults.exitUntilCollapsedScrollBehavior() else TopAppBarDefaults.pinnedScrollBehavior()
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = p.surface.base, scrolledContainerColor = p.surface.base,
        titleContentColor = p.text.primary, navigationIconContentColor = p.accent.default,
    )
    val nav: @Composable () -> Unit = {
        if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) { Icon(Sf("chevron.left"), 24.dp) }
    }
    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            if (large) {
                // 높이: 접힘 56(Android 앱바) + 큰 제목 줄 56 — M3 기본 152는 iOS 큰 제목(44+52)보다 훨씬 높다
                LargeTopAppBar(title = { Text(title) }, navigationIcon = nav, collapsedHeight = 56.dp, expandedHeight = 112.dp, colors = colors, scrollBehavior = behavior)
            } else {
                // 작은 제목은 iOS 스택 헤더처럼 가운데(데이터 관리, A-41 — RN은 가운데)
                CenterAlignedTopAppBar(title = { Text(title, style = rnText(NAV_TITLE, NAV_TITLE_LINE, FontWeight.SemiBold)) }, navigationIcon = nav, expandedHeight = 56.dp, colors = colors, scrollBehavior = behavior)
            }
        },
        containerColor = p.surface.base,
        contentWindowInsets = WindowInsets(0),
    ) { padding -> Box(Modifier.padding(padding).fillMaxSize()) { content() } }
}

// MARK: 시트

/** 시트는 한 번에 하나(Router.sheet). 전체 높이, 아래로 스와이프·바깥 탭·뒤로가기로 닫힌다. 종류가 바뀌면 새로 연다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetHost(sheet: Sheet, router: Router) {
    key(sheet::class) {
        ModalBottomSheet(
            onDismissRequest = router::dismissSheet,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl),
            containerColor = LocalPalette.current.surface.base,
            dragHandle = null,
        ) {
            Box(Modifier.fillMaxSize()) {
                when (sheet) {
                    is Sheet.ChampionSelect -> ChampionSelectScreen(sheet.mode, sheet.headliner)
                    is Sheet.TierlistChampion -> TierlistChampionScreen(sheet.key)
                }
            }
        }
    }
}
