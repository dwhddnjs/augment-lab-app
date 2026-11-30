package com.augmentlab.feature.custom.selected

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.surface.pressable
import kotlin.math.roundToInt

/** 목록 행의 아이콘 틀 크기. 빈 칸 힌트도 이 높이에 맞춰 같은 자리에 앉는다. */
internal val PICK_ROW_ICON = 30.dp
/** 증강 타일은 테두리 안에 아이콘을 0.75로 그린다 — 아이템도 같은 비율(RN `Math.round(30 × 0.75)`). */
internal val PICK_ROW_IMAGE = (PICK_ROW_ICON.value * 0.75f).roundToInt().dp
/** 행 모서리에 얹는 제거 배지 */
internal val REMOVE_BADGE = 14.dp
private val LEFT_ACCENT = 3.dp

/**
 * 커스텀 패널 아래 절반의 한 칸(왼쪽 증강 · 오른쪽 아이템) (RN `pick-column.tsx`).
 * 지금 담기는 칸만 accent 테두리로 **항상** 켠다 — 드래그 중이 아니어도 어디로 담기는지 보인다.
 * 손가락이 드롭 경계를 넘으면 그 칸 위에 어두운 베일 + 트레이 글리프를 얹는다(경계 계산은 화면 몫).
 * 반대편 칸 전환 탭은 칸 전체를 덮는 한 겹이 아니라 머리 · 각 행 · 목록 아래 빈자리가 각자 받는다 — 안쪽 목록이 스크롤돼야 한다.
 *
 * @param count "3/6"
 * @param onSwitch 이 칸으로 전환. 이미 이 칸이면 null — 눌러도 아무 일이 없어야 한다.
 */
@Composable
internal fun PickColumn(
    label: String,
    count: String,
    active: Boolean,
    dropping: Boolean,
    onSwitch: (() -> Unit)?,
    switchLabel: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPalette.current
    val lg = Radius.shape(Radius.lg)
    Column(modifier) {
        val style = rnText(10f, 13f, FontWeight.SemiBold)
        Row(
            Modifier
                .fillMaxWidth()
                .pressable(if (onSwitch == null) 1f else 0.6f, enabled = onSwitch != null, onClickLabel = switchLabel) { onSwitch?.invoke() }
                .padding(start = Spacing.half, end = Spacing.half, bottom = Spacing.one),
        ) {
            Text(label, Modifier.weight(1f), color = p.text.secondary, style = style)
            Text(count, color = p.text.tertiary, style = style)
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = Spacing.two)
                .clip(lg)
                // 굵기는 그대로 둔다 — 바꾸면 강조될 때마다 안쪽 목록이 1dp 밀린다.
                .border(1.dp, if (active) p.accent.default else p.border.subtle, lg),
        ) {
            content()
            // 담긴 행을 색으로 덮지 않는다 — 어둡게 깔고 "여기 놓으라"는 글리프만 띄운다.
            if (active && dropping) {
                Box(Modifier.matchParentSize().background(p.surface.overlay), contentAlignment = Alignment.Center) {
                    Icon(Mci("arrow-down-circle-outline"), 28.dp, tint = p.accent.default)
                }
            }
        }
    }
}

/** 담은 목록 — 행 사이 4, 아래는 내비게이션 바만큼 띄운다. 행 아래 빈자리를 눌러도 칸이 바뀐다. */
@Composable
internal fun PickList(bottomInset: Dp, onSwitch: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().switchTap(onSwitch)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.one).padding(bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(Spacing.one),
            content = content,
        )
    }
}

/** 행 오른쪽 위 모서리의 유일한 제거 수단 — 행 자체는 칸 전환이다. tertiary로 낮춰 지울 때만 눈에 들어오게 한다. */
@Composable
internal fun RemoveBadge(label: String, modifier: Modifier = Modifier, onPress: () -> Unit) {
    // RN hitSlop 10 — 행 안쪽(왼쪽·아래)으로만 넓힌다. 행 밖은 Compose가 터치를 주지 않는다.
    Box(
        modifier
            .pressable(0.5f, onClickLabel = label, onClick = onPress)
            .padding(start = 10.dp, bottom = 10.dp, top = Spacing.half, end = Spacing.half),
    ) {
        Icon(Mci("close-circle-outline"), REMOVE_BADGE, tint = LocalPalette.current.text.tertiary)
    }
}

/** 빈 칸은 "여기에 넣는 자리"로 보여야 한다 — 담긴 행과 같은 크기·자리의 점선 한 칸. 아래 빈자리까지 눌린다. */
@Composable
internal fun EmptyHint(text: String, onPress: (() -> Unit)?) {
    val p = LocalPalette.current
    val border = p.border.default
    Box(Modifier.fillMaxSize().switchTap(onPress)) {
        Box(
            Modifier
                .padding(Spacing.one)
                .fillMaxWidth()
                .height(PICK_ROW_ICON + Spacing.two)
                .drawBehind {
                    // RN 점선 = 두께 × 3
                    val w = 1.dp.toPx()
                    drawRoundRect(
                        border,
                        topLeft = Offset(w / 2, w / 2),
                        size = Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(Radius.md.toPx() - w / 2),
                        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 3, w * 3))),
                    )
                }
                .padding(horizontal = Spacing.two),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = p.text.tertiary, style = rnText(11f, 15f), textAlign = TextAlign.Center)
        }
    }
}

/** 물결·흐림 없는 칸 전환 탭. null이면 아무것도 얹지 않는다. */
@Composable
private fun Modifier.switchTap(onSwitch: (() -> Unit)?): Modifier =
    if (onSwitch == null) this
    else clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onSwitch)

/**
 * 왼쪽 테두리만 굵은 행 바탕(RN `borderLeftWidth: 3` + `borderRadius: md`).
 * ponytail: 안쪽 모서리를 원으로 근사했다(RN은 가로 5 × 세로 8 타원). 3dp 띠라 차이가 작다.
 */
internal fun Modifier.leftAccentBackground(accent: Color, fill: Color): Modifier = drawBehind {
    val r = Radius.md.toPx()
    val a = LEFT_ACCENT.toPx()
    drawRoundRect(accent, cornerRadius = CornerRadius(r))
    val inner = RoundRect(
        left = a, top = 0f, right = size.width, bottom = size.height,
        topLeftCornerRadius = CornerRadius(r - a), bottomLeftCornerRadius = CornerRadius(r - a),
        topRightCornerRadius = CornerRadius(r), bottomRightCornerRadius = CornerRadius(r),
    )
    drawPath(Path().apply { addRoundRect(inner) }, fill)
}
