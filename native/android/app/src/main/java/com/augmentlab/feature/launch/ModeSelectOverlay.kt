package com.augmentlab.feature.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LaunchMode
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.BottomTabInset
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Palette
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import kotlin.math.pow

// RN `components/navigation/mode-select-overlay.tsx`. spec launch.md §1, design-system §3.3.

private val L = L10n(
    ko = mapOf("aram" to "칼바람", "custom" to "커스텀"),
    en = mapOf("aram" to "ARAM", "custom" to "Custom"),
)

/** + 버튼이 아래에 있어 가까운 쪽부터 쌓는다 — 진입점 순서(칼바람→커스텀)의 역순. 위에서부터 그린다. */
private val Modes = listOf(LaunchMode.Custom, LaunchMode.Aram)
private val Icons = mapOf(LaunchMode.Aram to "snowflake", LaunchMode.Custom to "tune-variant")

/** 배경이 라이트·다크 모두 어두운 딤이라 모드와 무관하게 다크 민트(라이트 민트는 어두워 안 보인다) */
private val OnScrimAccent = Palette.Dark.accent.default

private val CircleSize = 60.dp
private val CircleBorder = 1.5.dp
private val IconSize = 24.dp
private val PaddingRight = 22.dp
/** 등장 간격·거리 — 짧아야 "순서대로 톡톡" 튀어나온다 */
private const val STAGGER_MS = 70
private const val RISE_DP = 20f
private const val ENTER_MS = 220
/** Reanimated `Easing.out(Easing.cubic)` */
private val OutCubic = Easing { 1 - (1 - it).pow(3) }

/** `+`를 누르면 뜨는 딤 오버레이. 배경 페이드(150ms)는 셸이 건다. 딤을 누르면 닫힌다. */
@Composable
fun ModeSelectOverlay() {
    val router = LocalRouter.current
    val t = L.t()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + BottomTabInset + Spacing.three
    Box(
        Modifier
            .fillMaxSize()
            .background(LocalPalette.current.surface.overlay)
            .clickable(remember { MutableInteractionSource() }, indication = null) { router.back() },
    ) {
        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = PaddingRight, bottom = bottom),
            verticalArrangement = Arrangement.spacedBy(Spacing.three),
        ) {
            // 칼바람(+ 바로 위)이 0ms, 그 위 커스텀이 70ms
            Modes.forEachIndexed { i, mode ->
                ModeButton(mode, t(mode.id), delayMs = (Modes.size - 1 - i) * STAGGER_MS) { router.presentChampionSelect(mode) }
            }
        }
    }
}

@Composable
private fun ModeButton(mode: LaunchMode, label: String, delayMs: Int, onClick: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(ENTER_MS, delayMs, OutCubic)) }
    val rise = with(LocalDensity.current) { RISE_DP.dp.toPx() }
    Column(
        Modifier
            .graphicsLayer {
                alpha = progress.value
                translationY = (1 - progress.value) * rise
            }
            .size(CircleSize)
            .clip(CircleShape)
            .border(CircleBorder, OnScrimAccent, CircleShape)
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.half, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Mci(Icons.getValue(mode)), IconSize, tint = OnScrimAccent)
        Text(label, color = OnScrimAccent, style = rnText(TypeStyle.Caption))
    }
}
