package com.augmentlab.feature.aram.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.toColor
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 오른쪽 front 서랍 (RN `react-native-drawer-layout` 기본값 그대로, iOS `SideDrawer.swift`). spec/design-system.md §3.10.
 * - 폭 min(340, 화면 폭 × 0.38), 배경 `surface.base`, 딤 rgba(0,0,0,0.5) × 진행도, 딤을 누르면 닫힌다.
 * - 스프링 stiffness 1000 · damping 500 · mass 3(iOS처럼 임계 감쇠로 돈다), 동작 줄이기 무시. 그릴 때 0~1로 자른다(overshootClamping).
 * - 스와이프: 닫혀 있으면 오른쪽 가장자리 32에서만, 열려 있으면 어디서나. 가로 5에 시작, 세로가 먼저 5면 포기.
 *   손을 떼면 60 넘게 끌었거나 5 넘게 + 속도 500 초과면 그 방향으로, 아니면 원래대로.
 * - [swipeEnabled]: 칼바람은 등장 연출이 끝난 뒤부터, 커스텀은 끔.
 * - 열려 있으면 시스템 뒤로가기가 서랍을 닫는다(android-mapping §6 시트·모달). 드래프트 화면의 BackHandler보다 **뒤에** 호출해야 이긴다.
 *
 * @param panel 서랍 내용. 인자는 서랍 실제 폭.
 */
@Composable
fun SideDrawer(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    swipeEnabled: Boolean = true,
    panel: @Composable (width: Dp) -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    val progress = remember { Animatable(if (open) 1f else 0f) }
    val scope = rememberCoroutineScope()
    val isOpen by rememberUpdatedState(open)
    val setOpen by rememberUpdatedState(onOpenChange)
    // 손을 뗀 속도(진행도/초). 열림 상태가 바뀌어 아래 effect가 돌 때 한 번 쓰고 비운다.
    val release = remember { FloatArray(1) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = min(MAX_WIDTH, maxWidth * WIDTH_RATIO)

        suspend fun settle(target: Boolean, velocity: Float) {
            progress.animateTo(if (target) 1f else 0f, SPRING, velocity)
        }
        LaunchedEffect(open) {
            val v = release[0]
            release[0] = 0f
            settle(open, v)
        }
        BackHandler(enabled = open) { onOpenChange(false) }

        Box(
            Modifier.fillMaxSize().pointerInput(swipeEnabled, width) {
                if (!swipeEnabled) return@pointerInput
                val drawerPx = width.toPx()
                val edgePx = EDGE.toPx()
                val minOffsetPx = MIN_OFFSET.toPx()
                val minDistancePx = MIN_DISTANCE.toPx()
                val minVelocityPx = MIN_VELOCITY.toPx()
                awaitEachGesture {
                    // Initial 패스로 자식보다 먼저 본다. 시작 전엔 소비하지 않아 버튼 탭을 막지 않는다.
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val screen = size.width.toFloat()
                    if (!isOpen && down.position.x < screen - edgePx) return@awaitEachGesture
                    // 열린 서랍 바깥(딤)에서 잡았으면 손가락이 서랍 끝에 닿을 때까지 서랍이 따라오지 않는다(RN front 동작).
                    val touchDistance = (screen - drawerPx - down.position.x).coerceIn(0f, screen)
                    var total = Offset.Zero
                    // 활성화 판정: 세로 5가 먼저면 포기
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) return@awaitEachGesture
                        total += change.position - change.previousPosition
                        if (abs(total.x) > minOffsetPx && abs(total.x) >= abs(total.y)) break
                        if (abs(total.y) > minOffsetPx) return@awaitEachGesture
                    }
                    val startProgress = progress.value.coerceIn(0f, 1f)
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            tracker.addPosition(change.uptimeMillis, change.position)
                            break
                        }
                        total += change.position - change.previousPosition
                        tracker.addPosition(change.uptimeMillis, change.position)
                        change.consume() // 잡은 뒤엔 밑의 버튼·스크롤이 받지 않게
                        // 서랍 위치(0 = 열림, 폭 = 닫힘)
                        val x = ((1 - startProgress) * drawerPx + total.x - touchDistance).coerceIn(0f, drawerPx)
                        scope.launch { progress.snapTo(1 - x / drawerPx) }
                    }
                    val dx = total.x
                    val vx = tracker.calculateVelocity().x
                    val decided = (abs(dx) > minOffsetPx && abs(vx) > minVelocityPx) || abs(dx) > minDistancePx
                    // 오른쪽 서랍: 왼쪽으로 밀면 열린다
                    val next = if (decided) (if (vx == 0f) dx else vx) < 0 else isOpen
                    val velocity = -vx / drawerPx
                    if (next != isOpen) {
                        release[0] = velocity
                        setOpen(next)
                    } else {
                        scope.launch { settle(next, velocity) }
                    }
                }
            },
        ) {
            Box(Modifier.fillMaxSize().semantics { if (open) hideFromAccessibility() }) { content() }

            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(DIM.toColor())
                    .then(if (open) Modifier.pointerInput(Unit) { detectTapGestures { setOpen(false) } } else Modifier),
            )

            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(width)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = (1 - progress.value.coerceIn(0f, 1f)) * size.width }
                    .background(palette.surface.base)
                    .pointerInput(Unit) {} // 서랍 빈 곳의 탭이 밑 화면으로 새지 않게
                    // 오른쪽 안전 영역(가로 노치)은 두지 않는다 — 그리드가 서랍 끝까지 찬다.
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)),
            ) { panel(width) }
        }
    }
}

private val MAX_WIDTH = 340.dp
private const val WIDTH_RATIO = 0.38f
private val EDGE = 32.dp
private val MIN_OFFSET = 5.dp
private val MIN_DISTANCE = 60.dp
/** dp/초 */
private val MIN_VELOCITY = 500.dp
private const val DIM = "rgba(0,0,0,0.5)"

/**
 * RN 스프링 mass 3 · stiffness 1000 · damping 500을 Compose(질량 1) 값으로 바꾼 것.
 * stiffness = k/m = 333.3. 계산상 감쇠비는 500 / (2√3000) ≈ 4.56이지만 iOS `interpolatingSpring`은 과감쇠를 막아
 * (`Spring(allowOverDamping: false)`) 임계 감쇠 1로 돈다 — 4.56 그대로면 1초 뒤에도 13% 덜 열려 iOS(0.4초)보다 4배 느렸다.
 * visibilityThreshold: RN rest 0.01px를 진행도로 — 340 폭 기준 0.00003, 넉넉히 1e-4.
 */
private val SPRING = spring(dampingRatio = 1f, stiffness = 333.33f, visibilityThreshold = 0.0001f)
