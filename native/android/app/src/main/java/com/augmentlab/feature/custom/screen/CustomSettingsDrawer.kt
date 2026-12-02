package com.augmentlab.feature.custom.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.hairline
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
/** 원본 `SideDrawer`와 같은 값(RN mass 3 · stiffness 1000 · damping 500 → 질량 1) */
private val SPRING = spring(dampingRatio = 4.564f, stiffness = 333.33f, visibilityThreshold = 0.0001f)

/** iOS insetGrouped 행 좌우 여백 */
private val ROW_INSET = 20.dp
/** 그룹(제목+컨트롤) 사이. 제목↔컨트롤은 [Spacing.two]로 붙여 묶음이 읽히게 한다. */
private val GROUP_GAP = Spacing.four
private val SEGMENT_HEIGHT = 32.dp

/** 서랍 내용 (RN `custom-settings-drawer.tsx`): 퀵모드 스위치 · 정렬 세그먼트(증강에만 적용). 행 카드는 벗긴다 — 컨트롤이 스스로 배경을 그린다. */
@Composable
internal fun CustomSettingsPanel(draft: CustomDraft, onChange: (CustomDraft) -> Unit) {
    val p = LocalPalette.current
    val t = L.t()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = ROW_INSET).padding(top = Spacing.four + Spacing.three),
        verticalArrangement = Arrangement.spacedBy(GROUP_GAP),
    ) {
        Group(t("control")) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(t("quick"), Modifier.weight(1f), style = rnText(13f, 18f), color = p.text.primary)
                Switch(
                    draft.quickMode, { onChange(draft.copy(quickMode = it)) },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = p.accent.default, checkedThumbColor = p.accent.onAccent, checkedBorderColor = p.accent.default,
                        uncheckedTrackColor = p.surface.raised, uncheckedThumbColor = p.text.tertiary, uncheckedBorderColor = p.border.default,
                    ),
                )
            }
        }
        Group(t("sortTitle")) {
            val entries = SortKey.entries
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(SEGMENT_HEIGHT)) {
                entries.forEachIndexed { i, key ->
                    SegmentedButton(
                        selected = draft.sort == key,
                        onClick = { onChange(draft.copy(sort = key)) },
                        shape = SegmentedButtonDefaults.itemShape(i, entries.size),
                        icon = {},
                        border = BorderStroke(hairline(), p.border.default),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = p.accent.default, activeContentColor = p.accent.onAccent,
                            inactiveContainerColor = p.surface.raised, inactiveContentColor = p.text.primary,
                        ),
                    ) { Text(t(key.name), style = rnText(13f, 18f), maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, control: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
        Text(title, style = rnText(TypeStyle.Caption), color = LocalPalette.current.text.secondary)
        control()
    }
}
