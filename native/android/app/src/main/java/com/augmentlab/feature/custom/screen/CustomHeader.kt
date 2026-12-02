package com.augmentlab.feature.custom.screen

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.augmentlab.core.custom.CustomDraft.PickTarget
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.surface.GlassSurface
import com.augmentlab.ui.surface.pressable

private val L = L10n(
    ko = mapOf(
        "placeholder" to "증강 이름을 입력해주세요", "placeholderItem" to "아이템 이름을 입력해주세요", "clear" to "지우기",
        "augment" to "증강", "item" to "아이템", "toggleLabel" to "증강 · 아이템 전환",
    ),
    en = mapOf(
        "placeholder" to "Search augments by name", "placeholderItem" to "Search items by name", "clear" to "Clear",
        "augment" to "Augment", "item" to "Item", "toggleLabel" to "Augment / Item",
    ),
)

/** 검색 필드·토글 공통 높이 — 44 원형 버튼 사이에서 눌리지 않을 만큼만 */
private val FIELD_HEIGHT = 32.dp
/** 가로 화면이라 제한이 없으면 헤더 전체로 늘어난다 */
private val FIELD_MAX = 300.dp
private val SEARCH_ICON = 15.dp
private val CLEAR_ICON = 14.dp
private const val FIELD_TEXT = 13f

/**
 * 헤더 가운데 이름 검색 (RN `augment-search-field.tsx`). 토글이 가리키는 쪽(증강/아이템)을 찾는다 — 안내 문구만 바뀌고
 * 실제 필터링은 `CustomDraft.list`·`itemList`가 같은 query로 한쪽에만 건다. 폭은 부르는 쪽이 `min(300, 남은 폭)`으로 준다.
 */
@Composable
internal fun AugmentSearchField(value: String, target: PickTarget, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val t = L.t()
    val focus = LocalFocusManager.current
    val style = rnText(FIELD_TEXT, FIELD_TEXT * 1.2f).copy(color = p.text.primary)
    GlassSurface(modifier.height(FIELD_HEIGHT), shape = Radius.shape(Radius.full)) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = Spacing.double),
            horizontalArrangement = Arrangement.spacedBy(Spacing.two),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Mci("magnify"), SEARCH_ICON, tint = p.text.tertiary)
            BasicTextField(
                value, onChange,
                Modifier.weight(1f),
                textStyle = style,
                singleLine = true,
                cursorBrush = SolidColor(p.accent.default),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                decorationBox = { field ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                t(if (target == PickTarget.Item) "placeholderItem" else "placeholder"),
                                style = style.copy(color = p.text.tertiary), maxLines = 1,
                            )
                        }
                        field()
                    }
                },
            )
            if (value.isNotEmpty()) {
                // RN hitSlop 8 — 높이 32 안에서 패딩으로 넓힌다
                Box(Modifier.pressable(0.7f, onClickLabel = t("clear")) { onChange("") }.padding(Spacing.two)) {
                    Icon(Mci("close-circle"), CLEAR_ICON, tint = p.text.tertiary)
                }
            }
        }
    }
}

/** 노브 폭 = 세그먼트 폭이어야 좌우 끝 여백이 둘 다 [PAD]로 같다. 가장 긴 라벨("Augment") 기준. */
private val SEG = 58.dp
private val PAD = Spacing.one
private val KNOB_H = FIELD_HEIGHT - PAD * 2
private const val KNOB_MS = 180
private val InOutQuad = Easing { t -> if (t < 0.5f) 2 * t * t else 1 - 2 * (1 - t) * (1 - t) }

/**
 * 헤더의 증강↔아이템 전환 (RN `pick-target-toggle.tsx`, spec/design-system.md §3.6). 트랙 전체가 버튼 하나 — 누를 때마다 반대편.
 * 노브 위치는 [target]에서 곧바로 파생한다(따로 들면 두 번 연달아 눌렀을 때 노브와 실제 값이 갈라선다).
 */
@Composable
internal fun PickTargetToggle(target: PickTarget, onToggle: () -> Unit) {
    val p = LocalPalette.current
    val t = L.t()
    val view = LocalView.current
    val knobX by animateDpAsState(if (target == PickTarget.Item) SEG else 0.dp, tween(KNOB_MS, easing = InOutQuad), label = "knob")
    val current = t(if (target == PickTarget.Item) "item" else "augment")
    val full = Radius.shape(Radius.full)

    GlassSurface(
        Modifier
            .size(SEG * 2 + PAD * 2, FIELD_HEIGHT)
            .border(hairline(), p.border.subtle, full)
            // 두 라벨은 그림일 뿐 — 무엇을 바꾸는 스위치인지와 지금 어느 쪽인지를 따로 알린다
            .semantics { contentDescription = t("toggleLabel"); stateDescription = current }
            .pressable(1f, role = Role.Switch) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) // iOS selection
                onToggle()
            },
        shape = full,
    ) {
        GlassSurface(
            Modifier.offset(x = PAD + knobX, y = PAD).size(SEG, KNOB_H),
            shape = full,
        ) { Box(Modifier.fillMaxSize().background(p.accent.subtle)) }
        Row(Modifier.fillMaxHeight().padding(horizontal = PAD).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
            for (key in PickTarget.entries) {
                Box(Modifier.width(SEG), contentAlignment = Alignment.Center) {
                    Text(
                        t(if (key == PickTarget.Item) "item" else "augment"),
                        style = rnText(11f, 16f, FontWeight.Bold), maxLines = 1,
                        color = if (key == target) p.accent.default else p.text.tertiary,
                    )
                }
            }
        }
    }
}

/** 검색 + 토글 묶음 — 헤더 폭 기준 정중앙(좌 1개·우 2개 버튼 수가 달라 Row로 나누면 왼쪽으로 밀린다). 빈 자리는 탭이 밑 버튼으로 통과한다. */
@Composable
internal fun HeaderCenter(query: String, target: PickTarget, onQuery: (String) -> Unit, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.two, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        AugmentSearchField(query, target, onQuery, Modifier.weight(1f, fill = false).widthIn(max = FIELD_MAX).fillMaxWidth())
        PickTargetToggle(target, onToggle)
    }
}
