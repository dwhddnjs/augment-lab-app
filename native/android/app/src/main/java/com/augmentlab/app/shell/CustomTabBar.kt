package com.augmentlab.app.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import com.augmentlab.ui.common.IosAlertState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mi
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.surface.TabBarBlur
import com.augmentlab.ui.surface.iosGlass

private val L = L10n(
    ko = mapOf("home" to "메인", "tierlist" to "티어리스트", "mypage" to "마이페이지", "plus" to "추가"),
    en = mapOf("home" to "Home", "tierlist" to "Tier List", "mypage" to "My Page", "plus" to "Add"),
)

/**
 * iOS 26 탭바 치수 — iPhone 17 Pro 3x 캡처에서 잰 값(2026-12-05).
 * 캡슐(탭 셋) 높이 62 · 좌우 21 · 화면 아래 21 · 캡슐과 + 원 사이 8. 선택 캡슐은 안쪽 4, 폭은 안쪽 폭의 35%.
 */
private object Bar {
    /** 알림이 뜰 때 틴트가 회색으로 바뀌는 시간(알림 등장 250과 같게) */
    const val TINT_MS = 250
    val Height = 62.dp
    val Side = 21.dp
    val Gap = 8.dp
    val Inset = 4.dp
    const val SELECTION_RATIO = 0.35f
    /** 아이콘 가운데 · 라벨 가운데 — 캡슐 윗변에서 */
    val IconCenter = 24.dp
    val LabelCenter = 45.5.dp
    val LabelLine = 12.dp
    const val LABEL = 10f
    /** MI account-circle은 24 칸에 지름 20 원 → iOS 원 22.7에 맞춘 크기 */
    val PersonIcon = 27.2.dp
}

/**
 * 떠 있는 탭바가 화면 아래에서 차지하는 높이(탭바 윗변 ~ 화면 아래). iOS 26 TabView가 본문에 주는 하단 안전 영역과 같다.
 * 탭바가 빠진 화면(빌드 상세)에선 0. 스크롤 본문은 끝 여백에 이 값을 더한다.
 */
val LocalTabBarInset = compositionLocalOf { 0.dp }

/** 탭바 아랫변 ~ 화면 아래. 제스처 내비(얇은 막대)면 iOS처럼 21, 3버튼 내비면 버튼 줄 위로 올린다. */
@Composable
fun tabBarBottomGap(): Dp {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (nav <= 32.dp) Bar.Side else nav + Bar.Gap
}

@Composable
fun tabBarInset(): Dp = tabBarBottomGap() + Bar.Height

/**
 * iOS 26 탭바 밑 가장자리 효과 — 탭바 근처 본문을 바탕색으로 덮는다(흐림 없음). 3x 캡처(티어리스트 다크·라이트)를
 * 탭바를 숨긴 원본과 회귀: 탭바 윗변에서 위로 잰 거리(pt) → 세기. 아랫변부터 화면 끝까지 [EDGE_BELOW].
 * 탭바 유리는 이 효과 전의 본문을 비춘다(유리 안 투과가 위·아래 같다) — 녹화 레이어 밖, 탭바 밑에 그린다.
 */
private val EdgeAbove = listOf(23f to 0f, 19f to 0.12f, 16f to 0.2f, 0f to 0.22f)
private const val EDGE_BELOW = 0.8f

@Composable
fun TabBarEdgeEffect(modifier: Modifier = Modifier) {
    val base = LocalPalette.current.surface.base
    val top = EdgeAbove.first().first.dp
    val height = top + tabBarInset()
    val stops = EdgeAbove.map { (d, a) -> (top - d.dp) / height to base.copy(alpha = a) } +
        listOf((top + Bar.Height) / height to base.copy(alpha = EDGE_BELOW), 1f to base.copy(alpha = EDGE_BELOW))
    Box(modifier.fillMaxWidth().height(height).background(Brush.verticalGradient(*stops.toTypedArray())))
}

/**
 * 하단 탭바 (iOS 26 시스템 탭바 모양). 메인 / 티어리스트 / 마이페이지 캡슐 + 오른쪽 원형 `+`.
 * `+`는 탭 전환 없이 모드 선택만 연다. 선택 캡슐은 스프링으로 미끄러진다. 눌림 물결 없음.
 */
@Composable
fun CustomTabBar(router: Router, modifier: Modifier = Modifier) {
    val ios = LocalPalette.current.ios
    val t = L.t()
    val tabs = listOf(AppTab.Home to t("home"), AppTab.Tierlist to t("tierlist"), AppTab.MyPage to t("mypage"))
    val dimmed = IosAlertState.shown > 0
    val tabTint by animateColorAsState(if (dimmed) ios.tabTintDimmed else ios.tabTint, tween(Bar.TINT_MS), label = "tint")
    val content by animateColorAsState(if (dimmed) ios.glassContentDimmed else ios.glassContent, tween(Bar.TINT_MS), label = "content")
    // + 탭(role: .search)은 틴트를 따라가서 알림 중엔 선택 탭처럼 회색이 된다
    val plus by animateColorAsState(if (dimmed) ios.tabTintDimmed else ios.glassContent, tween(Bar.TINT_MS), label = "plus")
    Row(
        modifier.fillMaxWidth().padding(start = Bar.Side, end = Bar.Side, bottom = tabBarBottomGap()).height(Bar.Height),
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxSize().iosGlass(CircleShape, backdrop = TabBarBlur).clip(CircleShape)) {
            val inner = maxWidth - Bar.Inset * 2
            val selW = inner * Bar.SELECTION_RATIO
            val step = (inner - selW) / (tabs.size - 1)
            val index = tabs.indexOfFirst { it.first == router.tab }.coerceAtLeast(0)
            val x by animateDpAsState(step * index, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "tab")
            Box(
                Modifier.offset(x = Bar.Inset + x, y = Bar.Inset).size(selW, Bar.Height - Bar.Inset * 2)
                    .background(ios.glassSelected, CircleShape),
            )
            tabs.forEachIndexed { i, (tab, label) ->
                val selected = router.tab == tab
                val color = if (selected) tabTint else content
                Box(
                    Modifier.offset(x = Bar.Inset + step * i).width(selW).fillMaxSize()
                        .selectable(selected, remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { router.selectTab(tab) },
                ) {
                    Box(Modifier.align(Alignment.TopCenter).offset(y = Bar.IconCenter - 15.dp).height(30.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when (tab) {
                            AppTab.Home -> GlyphIcon(Glyph.House, color)
                            AppTab.Tierlist -> GlyphIcon(Glyph.Bars, color)
                            AppTab.MyPage -> Icon(Mi("account-circle"), Bar.PersonIcon, tint = color)
                        }
                    }
                    Text(
                        label,
                        Modifier.align(Alignment.TopCenter).offset(y = Bar.LabelCenter - Bar.LabelLine / 2).fillMaxWidth(),
                        color = color, maxLines = 1, textAlign = TextAlign.Center,
                        style = rnText(Bar.LABEL, Bar.LabelLine.value, FontWeight.SemiBold, scales = false),
                    )
                }
            }
        }
        Box(Modifier.width(Bar.Gap))
        Box(
            Modifier.size(Bar.Height).iosGlass(CircleShape, backdrop = TabBarBlur).clip(CircleShape)
                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { router.showModeSelect() }
                .semantics { contentDescription = t("plus") },
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(Glyph.Plus, plus) }
    }
}
