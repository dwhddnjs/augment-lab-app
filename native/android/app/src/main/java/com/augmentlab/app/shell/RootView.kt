package com.augmentlab.app.shell

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.augmentlab.ui.surface.LocalBackdrop
import androidx.activity.compose.BackHandler
import com.augmentlab.ui.surface.GlassCircleButton
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Glyph
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.core.Animatable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.augmentlab.ui.design.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.augmentlab.ui.common.LocalAlertTint
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.augmentlab.ui.design.LocalPalette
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
                // iOS 26처럼 탭바는 본문 위에 떠 있고, 본문은 탭바 밑까지 그려 스크롤 끝 여백(LocalTabBarInset)만 둔다.
                // 빌드 상세는 탭바를 덮는다 — 빠지면 인셋은 0(화면이 바닥 인셋을 직접 챙긴다).
                val inset = if (router.hidesTabBar) 0.dp else tabBarInset()
                // 탭 본문을 레이어에 녹화해 탭바 유리가 흐려 비춘다(iOS 26 탭바처럼 뒤 목록이 옅게 보인다)
                val backdrop = rememberGraphicsLayer()
                // 탭 화면 안의 메뉴(팝업 창)도 같은 레이어를 비춘다
                Box(Modifier.fillMaxSize().drawWithContent { backdrop.record { this@drawWithContent.drawContent() }; drawLayer(backdrop) }) {
                    CompositionLocalProvider(LocalTabBarInset provides inset, LocalAlertTint provides LocalPalette.current.accent.default, LocalBackdrop provides backdrop) { TabStacks(router) }
                }
                if (!router.hidesTabBar) CompositionLocalProvider(LocalBackdrop provides backdrop) { CustomTabBar(router, Modifier.align(Alignment.BottomCenter)) }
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
 * iOS 26 내비 바 치수(상태 바 아래 기준, iPhone 17 Pro 캡처 2026-12-05):
 * 버튼·작은 제목 줄 44, 그 아래 큰 제목 칸 62. 뒤로는 44 유리 원(왼쪽 16), 작은 제목은 17 semibold.
 */
private val NavRow = 44.dp
private val LargeArea = 62.dp
/** 큰 제목 줄 상자 위 — 글리프 윗변이 iOS(상태 바 + 62.3)와 같아지는 자리 */
private val LargeTitleTop = 14.1.dp
/** 뒤로 버튼 뒤 제목 시작(16 + 44 + 12) — `toolbarRole(.editor)`라 제목이 왼쪽에 붙는다 */
private val InlineTitleStart = Spacing.three + 44.dp + Spacing.double
private const val NAV_TITLE = 17f
private const val NAV_TITLE_LINE = 22f
/** iOS 26 큰 제목 34pt bold — Android 기본 한글 글꼴은 32sp에서 글리프 크기가 같다(캡처 비교) */
private const val LARGE_TITLE = 32f
private const val LARGE_TITLE_LINE = 40f

/**
 * iOS 26 스택 헤더. 큰 제목은 본문을 위로 끌면 먼저 접히고(펼침은 본문이 맨 위일 때만), 다 접히면 작은 제목이 나타난다.
 * 손을 떼면 반쯤 접힌 채로 두지 않고 가까운 쪽으로 붙는다(iOS 스냅). 배경 `surface.base`.
 */
@Composable
private fun ShellHeader(title: String, large: Boolean, onBack: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val backLabel = L.t()("back")
    val density = LocalDensity.current
    val maxPx = with(density) { LargeArea.toPx() }
    val offset = remember { Animatable(0f) } // 0 = 펼침 … -maxPx = 접힘
    val scope = rememberCoroutineScope()
    val connection = remember(large) {
        object : NestedScrollConnection {
            fun take(dy: Float): Float {
                val next = (offset.value + dy).coerceIn(-maxPx, 0f)
                val used = next - offset.value
                scope.launch { offset.snapTo(next) }
                return used
            }
            override fun onPreScroll(available: Offset, source: NestedScrollSource) =
                if (large && available.y < 0) Offset(0f, take(available.y)) else Offset.Zero
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) =
                if (large && available.y > 0) Offset(0f, take(available.y)) else Offset.Zero
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val v = offset.value
                if (large && v < 0f && v > -maxPx) offset.animateTo(if (v < -maxPx / 2) -maxPx else 0f, tween(200))
                return Velocity.Zero
            }
        }
    }
    val collapsed = if (large) -offset.value / maxPx else 1f
    Column(Modifier.fillMaxSize().background(p.surface.base).nestedScroll(connection)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Box(Modifier.fillMaxWidth().height(NavRow)) {
            if (onBack != null) {
                GlassCircleButton(onBack, backLabel, Modifier.align(Alignment.CenterStart).padding(start = Spacing.three)) {
                    // iOS chevron은 원 가운데보다 1.5 왼쪽에 놓인다(눈 중심)
                    GlyphIcon(Glyph.BackChevron, p.ios.glassContent, Modifier.offset(x = (-1.5).dp))
                }
            }
            Text(
                title,
                Modifier
                    .align(if (onBack != null) Alignment.CenterStart else Alignment.Center)
                    .padding(start = if (onBack != null) InlineTitleStart else 0.dp)
                    .graphicsLayer { alpha = ((collapsed - 0.85f) / 0.15f).coerceIn(0f, 1f) },
                color = p.text.primary, maxLines = 1,
                style = rnText(NAV_TITLE, NAV_TITLE_LINE, FontWeight.SemiBold),
            )
        }
        if (large) {
            Box(Modifier.fillMaxWidth().height(with(density) { (maxPx + offset.value).toDp() }).clipToBounds()) {
                Text(
                    title,
                    Modifier.offset { IntOffset(0, offset.value.roundToInt()) }.padding(start = Spacing.three, top = LargeTitleTop),
                    color = p.text.primary, maxLines = 1,
                    style = rnText(LARGE_TITLE, LARGE_TITLE_LINE, FontWeight.Bold),
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

// MARK: 시트

/** 시트는 한 번에 하나(Router.sheet). 전체 높이, 아래로 스와이프·바깥 탭·뒤로가기로 닫힌다. 종류가 바뀌면 새로 연다. */
private val SheetRadius = 38.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetHost(sheet: Sheet, router: Router) {
    key(sheet::class) {
        // iOS 26 큰 시트: 상태 바 바로 아래에서 시작(뒤는 50% 딤), 위 모서리 38. 시트 안 화면이 상태 바 여백을 따로 두지 않는다.
        ModalBottomSheet(
            onDismissRequest = router::dismissSheet,
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius),
            containerColor = LocalPalette.current.surface.base,
            scrimColor = LocalPalette.current.ios.sheetScrim,
            dragHandle = null,
            contentWindowInsets = { WindowInsets(0) },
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
