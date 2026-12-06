package com.augmentlab.ui.common

import androidx.compose.ui.text.style.LineBreak
import com.augmentlab.ui.design.hasHangul
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.surface.MenuBlur
import com.augmentlab.ui.surface.iosGlass
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.surface.glassSoftShadow

/**
 * iOS 26 `List(.insetGrouped)` 치수 — 마이페이지·데이터 관리 3x 캡처에서 잰 값(2026-12-05).
 * 카드 좌우 16 · 반경 26 · 한 줄 행 52.33 · 두 줄 행 68. 머리글 17 semibold 회색(카드 위 12.6), 꼬리글 13(카드 아래 10).
 * 구분선은 글자 시작(16+26+12)부터 카드 오른쪽 16 앞까지.
 */
object IosList {
    val CardRadius = 26.dp
    val RowMinHeight = 52.33.dp
    val RowPadH = Spacing.three
    val RowPadV = 14.dp
    val IconFrame = 26.dp
    val IconGap = Spacing.double
    val SeparatorStart = RowPadH + IconFrame + IconGap
    val Separator = 0.67.dp
    /** 머리글 글리프 아래 ~ 카드 위 12.6 */
    val HeaderBottom = 8.95.dp
    /** 카드 아래 ~ 꼬리글 글리프 위 10.3. 한글 꼬리글은 첫 줄 가운데가 카드 아래 15.5(데이터 관리 3x 캡처) → [FooterTopHangul] */
    val FooterTop = 8.5.dp
    val FooterTopHangul = 7.65.dp
    /** 본문 시작 ~ 첫 머리글 줄 상자. 큰 제목 화면은 글리프가 12.5 아래, 작은 제목 화면은 22.7 아래 */
    val ListTopLarge = 9.5.dp
    val ListTopInline = 18.9.dp // 3x 캡처(데이터 관리): 첫 머리글·카드가 1.0 낮았다
    /**
     * 섹션 사이: 꼬리글 글리프 아래 ~ 다음 머리글 글리프 위 20.7. 꼬리글이 없으면 카드 아래 ~ 30.4 → [NoFooterBottom]을 더 둔다.
     * 3x 캡처(데이터 관리): 꼬리글 있는 카드 아래 ~ 다음 카드 위 86.0 — 꼬리글 쪽 간격만 0.75 줄이고 꼬리글 없는 섹션(마이페이지)은 그대로.
     * 마이페이지 첫 카드 아래 ~ 둘째 카드 위 iOS 81.67(3x, 10차) — 0.67 모자라 더했다.
     */
    val SectionGap = 14.45.dp
    val NoFooterBottom = 12.62.dp
    const val ROW = 17f
    const val ROW_LINE = 22f
    const val NOTE = 13f
    const val NOTE_LINE = 15.5f
    /** 설정 행 설명(.footnote) 줄 간격 — 목록 꼬리글(16.2)보다 넓다 */
    const val ROW_NOTE_LINE = 18f
    /** 한글 각주는 iOS가 Apple SD Gothic Neo 줄 높이로 잡는다(데이터 관리 꼬리글 두 줄 상관 16.33, 3x) */
    const val NOTE_LINE_HANGUL = 16.33f
    const val HEADER = 17f
    const val HEADER_LINE = 22f
}

/** 섹션: 머리글 + 둥근 카드 + 꼬리글. 카드 안 행 사이 구분선은 [IosSeparator]로 호출측이 넣는다. */
@Composable
fun IosSection(header: String?, footer: String? = null, modifier: Modifier = Modifier, rows: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(modifier.fillMaxWidth()) {
        if (header != null) Text(
            header, Modifier.padding(start = Spacing.three, bottom = IosList.HeaderBottom),
            color = p.ios.secondaryLabel, style = rnText(IosList.HEADER, IosList.HEADER_LINE, FontWeight.SemiBold),
        )
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(IosList.CardRadius)).background(p.surface.raised)) { rows() }
        if (footer != null) Text(
            footer, Modifier.padding(start = Spacing.three, end = Spacing.three, top = if (footer.hasHangul()) IosList.FooterTopHangul else IosList.FooterTop),
            color = p.ios.secondaryLabel,
            // iOS 목록 각주(UIKit)는 한글을 음절 단위로 줄바꿈한다("비공식 앱\n입니다.")
            style = rnText(IosList.NOTE, if (footer.hasHangul()) IosList.NOTE_LINE_HANGUL else IosList.NOTE_LINE, FontWeight.Normal)
                .copy(lineBreak = LineBreak.Simple),
        ) else Box(Modifier.height(IosList.NoFooterBottom))
    }
}

/** 행 사이 구분선 — 글자 시작부터 카드 오른쪽 16 앞까지. iOS처럼 윗행 아랫변에 겹쳐 그려 행 높이(52.33)를 늘리지 않는다. */
@Composable
fun IosSeparator() {
    val color = LocalPalette.current.ios.separator
    Box(
        Modifier.padding(start = IosList.SeparatorStart, end = IosList.RowPadH).fillMaxWidth().height(0.dp)
            .drawBehind { drawRect(color, Offset(0f, -IosList.Separator.toPx()), Size(size.width, IosList.Separator.toPx())) },
    )
}

/** 행 바깥 틀 — 높이·여백·아이콘 칸. [content]는 라벨 이후(값·chevron 등). */
@Composable
fun IosRow(modifier: Modifier = Modifier, icon: @Composable () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = IosList.RowMinHeight).padding(horizontal = IosList.RowPadH, vertical = IosList.RowPadV),
        horizontalArrangement = Arrangement.spacedBy(IosList.IconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(IosList.IconFrame), contentAlignment = Alignment.Center) { icon() }
        content()
    }
}

/** 행 끝 chevron.right 13 */
@Composable
fun IosRowChevron() = GlyphIcon(Glyph.RowChevron, LocalPalette.current.ios.label)

/** iOS 26 세그먼트 치수: 높이 32 캡슐, 선택 칸은 칸에서 2.3 안쪽 캡슐(스프링으로 미끄러짐), 글자 13 흰색. */
private val SegmentHeight = 32.dp
private val SegmentInset = 2.3.dp
private const val SEGMENT_TEXT = 13f
private const val SEGMENT_LINE = 18f

/** iOS 26 세그먼트(`Picker(.segmented)`) — 내 빌드 필터·커스텀 설정 서랍 */
@Composable
fun IosSegmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val p = LocalPalette.current
    BoxWithConstraints(modifier.fillMaxWidth().height(SegmentHeight).clip(CircleShape).background(p.ios.segmentTrack)) {
        val seg = maxWidth / options.size
        val x by animateDpAsState(seg * selected, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow), label = "segment")
        Box(
            Modifier.offset(x = x + SegmentInset, y = SegmentInset).size(seg - SegmentInset * 2, SegmentHeight - SegmentInset * 2)
                .background(p.ios.segmentSelected, CircleShape),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .selectable(i == selected, interactionSource = null, indication = null, role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, color = p.ios.label, maxLines = 1, textAlign = TextAlign.Center,
                        style = rnText(SEGMENT_TEXT, SEGMENT_LINE, if (i == selected) FontWeight.SemiBold else FontWeight.Medium),
                    )
                }
            }
        }
    }
}

/** iOS 26 메뉴(Picker `.menu`) 치수 — 마이페이지 테마 메뉴 3x 캡처. 폭 250 · 반경 32 · 위아래 10 · 항목 42 · 체크 칸 왼쪽 */
private object Menu {
    val Width = 250.dp
    val Radius = 32.dp
    val PadV = 10.dp
    val Item = 42.dp
    val CheckStart = 15.dp
    val TextStart = 40.dp
    /** 메뉴 오른쪽 끝 = 카드 오른쪽 끝에서 16 안쪽. 아래 끝 = 카드 아래 끝에서 1.5 위 (테마·언어 메뉴 둘 다) */
    val End = 16.dp
    val AboveCardBottom = 1.5.dp
    /** 그림자가 팝업 창 끝에서 잘리지 않게 둘러 둔 여백(넓은 그림자 반경 + 아래 오프셋) */
    val ShadowRoom = 56.dp
}

/**
 * iOS 26 메뉴 — 누른 행 위에 겹쳐 뜨는 유리 패널(오른쪽 위에서 커지며 나타난다). 선택 항목은 왼쪽 체크.
 * 행을 감싼 Box 안에 둔다. iOS는 메뉴 아래 끝을 카드 아래 끝에 맞춘다 — [rowsBelow]는 이 행 아래 남은 행 수.
 */
@Composable
fun <T> IosMenu(expanded: Boolean, onDismiss: () -> Unit, options: List<Pair<T, String>>, selected: T, rowsBelow: Int, onSelect: (T) -> Unit) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    if (!state.currentState && !state.targetState) return
    val p = LocalPalette.current
    val offset = with(LocalDensity.current) {
        IntOffset((Menu.ShadowRoom - Menu.End).roundToPx(), (IosList.RowMinHeight * rowsBelow - Menu.AboveCardBottom + Menu.ShadowRoom).roundToPx())
    }
    // 그림자 여백이 화면 밖으로 나가도 창을 밀어 넣지 않는다(밀면 메뉴 자리가 옮겨진다)
    Popup(Alignment.BottomEnd, offset, onDismiss, PopupProperties(focusable = true, clippingEnabled = false)) {
        val origin = TransformOrigin(1f, 0.5f)
        AnimatedVisibility(
            state,
            enter = scaleIn(tween(MENU_IN), 0.6f, origin) + fadeIn(tween(MENU_IN)),
            exit = scaleOut(tween(MENU_OUT), 0.8f, origin) + fadeOut(tween(MENU_OUT)),
        ) {
            // 그림자 여백도 팝업 창 안이라 바깥 탭으로 안 닫힌다 — 여백을 누르면 닫는다
            Column(
                Modifier.pointerInput(Unit) { detectTapGestures { onDismiss() } }
                    .padding(Menu.ShadowRoom).pointerInput(Unit) { detectTapGestures { } }.width(Menu.Width)
                    .glassSoftShadow(RoundedCornerShape(Menu.Radius), p.ios.menuShadowAlpha)
                .iosGlass(RoundedCornerShape(Menu.Radius), p.ios.menuFill, backdrop = MenuBlur, backdropFill = p.ios.menuBackdropFill, shadow = false)
                    .padding(vertical = Menu.PadV),
            ) {
                options.forEach { (value, label) ->
                    Box(
                        Modifier.fillMaxWidth().height(Menu.Item)
                            .selectable(value == selected, interactionSource = null, indication = null, role = Role.RadioButton) {
                                onSelect(value); onDismiss()
                            },
                    ) {
                        if (value == selected) GlyphIcon(Glyph.MenuCheck, p.ios.label, Modifier.align(Alignment.CenterStart).padding(start = Menu.CheckStart))
                        Text(
                            label, Modifier.align(Alignment.CenterStart).padding(start = Menu.TextStart), color = p.ios.label, maxLines = 1,
                            style = rnText(IosList.ROW, IosList.ROW_LINE, FontWeight.Normal),
                        )
                    }
                }
            }
        }
    }
}

private const val MENU_IN = 220
private const val MENU_OUT = 150

/** iOS 26 스위치 치수 — 커스텀 설정 서랍 3x 캡처. 트랙 63×28 · 손잡이 37×24(안쪽 2) 흰 캡슐 */
private object Switch {
    val Width = 63.dp
    val Height = 28.dp
    val Knob = 37.dp
    val KnobHeight = 24.dp
    val Inset = 2.dp
}

/** iOS 26 스위치(`Toggle`) — 켜지면 트랙이 accent로 차고 손잡이가 오른쪽으로 미끄러진다 */
@Composable
fun IosSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val x by animateDpAsState(
        if (checked) Switch.Width - Switch.Knob - Switch.Inset else Switch.Inset,
        spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium), label = "switch",
    )
    val track by animateColorAsState(if (checked) p.accent.default else p.ios.switchOff, tween(SWITCH_MS), label = "track")
    Box(
        modifier.size(Switch.Width, Switch.Height).clip(CircleShape).background(track)
            .toggleable(checked, interactionSource = null, indication = null, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        Box(Modifier.offset(x = x, y = Switch.Inset).size(Switch.Knob, Switch.KnobHeight).background(p.ios.switchKnob, CircleShape))
    }
}

private const val SWITCH_MS = 200
