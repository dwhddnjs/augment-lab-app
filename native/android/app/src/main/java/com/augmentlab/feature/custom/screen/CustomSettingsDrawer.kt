package com.augmentlab.feature.custom.screen

import com.augmentlab.ui.common.IosSwitch
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.augmentlab.core.custom.CustomDraft
import com.augmentlab.core.custom.CustomDraft.SortKey
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.common.IosSegmented
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.toColor

private val L = L10n(
    ko = mapOf("control" to "조작", "quick" to "퀵모드", "sortTitle" to "정렬", "Default" to "기본", "Name" to "이름순", "Rarity" to "티어순"),
    en = mapOf("control" to "Control", "quick" to "Quick pick", "sortTitle" to "Sort", "Default" to "Default", "Name" to "Name", "Rarity" to "Tier"),
)

/**
 * 오른쪽 front 서랍 — 칼바람 `SideDrawer`(A-27, `feature.aram.drawer`)에서 스와이프만 뺀 복사본(피처끼리 import 금지 → 승격 후보).
 * 커스텀은 카드를 오른쪽 가장자리로 끌 때 서랍이 열리면 안 되어 ⚙ 탭으로만 연다. 폭·딤·스프링·뒤로가기는 원본과 같다(spec/design-system.md §3.10).
 */
@Composable
internal fun SettingsDrawer(open: Boolean, onOpenChange: (Boolean) -> Unit, panel: @Composable (width: Dp) -> Unit, content: @Composable () -> Unit) {
    val palette = LocalPalette.current
    val progress by animateFloatAsState(if (open) 1f else 0f, SPRING, label = "drawer")
    BackHandler(enabled = open) { onOpenChange(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = min(MAX_WIDTH, maxWidth * WIDTH_RATIO)
        Box(Modifier.fillMaxSize().semantics { if (open) hideFromAccessibility() }) { content() }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.coerceIn(0f, 1f) }
                .background(DIM.toColor())
                .then(if (open) Modifier.pointerInput(Unit) { detectTapGestures { onOpenChange(false) } } else Modifier),
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(width)
                .fillMaxHeight()
                .graphicsLayer { translationX = (1 - progress.coerceIn(0f, 1f)) * size.width }
                .background(palette.surface.base)
                .pointerInput(Unit) {} // 서랍 빈 곳의 탭이 밑 화면으로 새지 않게
                // 오른쪽 안전 영역은 두지 않는다 — 넣으면 컨트롤 오른쪽에 유령 여백이 생긴다(RN ignoreSafeArea)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)),
        ) { panel(width) }
    }
}

private val MAX_WIDTH = 340.dp
private const val WIDTH_RATIO = 0.38f
private const val DIM = "rgba(0,0,0,0.5)"
/** 원본 `SideDrawer`와 같은 값 — iOS처럼 임계 감쇠(과감쇠 막힘) */
private val SPRING = spring(dampingRatio = 1f, stiffness = 333.33f, visibilityThreshold = 0.0001f)

/**
 * iOS 서랍 안 위치 — 3x 캡처(2026-12-05). 내용은 서랍 왼쪽에서 32(insetGrouped 16 + 행 16), 세그먼트 오른쪽 끝은 서랍 끝에서 44,
 * 스위치는 30(행 끝 여백을 넘어 그려진다). 세로는 제목 글리프 75.7 · 스위치 90 · 정렬 제목 143.7 · 세그먼트 164.3.
 */
private val ROW_START = Spacing.five
private val SEGMENT_END = 44.dp
private val SWITCH_END = 30.dp
private val PANEL_TOP = 73.3.dp
private val TITLE_TO_CONTROL = 0.7.dp
private val SWITCH_TO_SORT = 23.3.dp
private val SORT_TITLE_TO_SEGMENT = 7.dp

/** 서랍 내용 (RN `custom-settings-drawer.tsx`): 퀵모드 스위치 · 정렬 세그먼트(증강에만 적용). 행 카드는 벗긴다 — 컨트롤이 스스로 배경을 그린다. */
@Composable
internal fun CustomSettingsPanel(draft: CustomDraft, onChange: (CustomDraft) -> Unit) {
    val p = LocalPalette.current
    val t = L.t()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = ROW_START, top = PANEL_TOP)) {
        GroupTitle(t("control"))
        Row(
            Modifier.fillMaxWidth().padding(top = TITLE_TO_CONTROL, end = SWITCH_END),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t("quick"), Modifier.weight(1f), style = rnText(13f, 18f), color = p.text.primary)
            IosSwitch(draft.quickMode, { onChange(draft.copy(quickMode = it)) })
        }
        GroupTitle(t("sortTitle"), Modifier.padding(top = SWITCH_TO_SORT))
        val entries = SortKey.entries
        IosSegmented(
            entries.map { t(it.name) }, entries.indexOf(draft.sort),
            Modifier.padding(top = SORT_TITLE_TO_SEGMENT, end = SEGMENT_END),
        ) { onChange(draft.copy(sort = entries[it])) }
    }
}

@Composable
private fun GroupTitle(title: String, modifier: Modifier = Modifier) =
    Text(title, modifier, style = rnText(TypeStyle.Caption), color = LocalPalette.current.text.secondary)
