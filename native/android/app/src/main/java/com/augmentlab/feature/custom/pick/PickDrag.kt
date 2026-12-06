package com.augmentlab.feature.custom.pick

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.custom.CustomDraft
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Item
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.ui.cards.AugmentTile
import com.augmentlab.ui.design.Radius
import kotlin.math.roundToInt

/** 드래그 중인 것. 고스트 모양과 담을 곳을 고른다. */
sealed interface DragPayload {
    val id: String

    data class AugmentPayload(val augment: Augment) : DragPayload {
        override val id get() = "augment-${augment.id}"
    }

    data class ItemPayload(val item: Item) : DragPayload {
        override val id get() = "item-${item.id}"
    }
}

/**
 * 왼쪽 그리드 → 오른쪽 패널로 끌어 담기 (RN `custom-screen.tsx`의 드래그 상태 + `drag-cell.tsx`). spec/design-system.md §3.9.
 * 화면(A-29d)이 [rememberPickDrag]로 하나 만들어 두 그리드·고스트·패널에 넘긴다:
 * - [boundary] = 본문 왼쪽 끝(root x, px) + [leftWidth] — 좌우 폭과 경계를 같은 숫자에서 낸다.
 * - 패널은 [dropping]만 읽는다(경계를 넘나들 때만 바뀐다 → 매 프레임 다시 그리지 않는다).
 * - 화면 맨 위에 [PickGhost]를 얹는다(그리드 안에 두면 왼쪽 패널 경계에서 잘린다).
 * 좌표는 모두 Compose root(드래프트 Dialog 창) 기준 px다.
 */
@Stable
class PickDrag(private val draft: MutableState<CustomDraft>, private val view: View) {
    /** 드롭 경계(root x, px). 그리드가 그려지기 전엔 무한대 — 아무것도 담기지 않는다. */
    var boundary by mutableFloatStateOf(Float.POSITIVE_INFINITY)

    /** 고스트에 그릴 것. null이면 드래그 중이 아니다. */
    var dragged by mutableStateOf<DragPayload?>(null)
        private set

    /** 손가락 위치(root px). 고스트가 레이아웃 단계에서만 읽는다. */
    var location by mutableStateOf(Offset.Zero)
        private set

    /** 손가락이 경계를 넘었는지. 같은 값을 다시 써도 상태는 바뀌지 않는다(snapshot 동등 비교). */
    private var overDrop by mutableStateOf(false)

    /** 패널의 드롭 베일 */
    val dropping get() = dragged != null && overDrop

    fun start(payload: DragPayload, at: Offset) {
        dragged = payload
        move(at)
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) // iOS medium
    }

    fun move(to: Offset) {
        location = to
        overDrop = to.x > boundary
    }

    /** [x]가 null이면 취소 — RN의 −1. 경계 왼쪽에서 놓아도 담지 않는다. */
    fun end(payload: DragPayload, x: Float?) {
        // 다른 셀의 드래그를 끝내지 않는다
        if (dragged?.id != payload.id) return
        dragged = null
        overDrop = false
        if (x != null && x > boundary) commit(payload)
    }

    /** 드롭 · 빠른 모드 탭 공통. 추가됨 = 가벼운 탭, 중복·가득 참 = 경고. */
    fun commit(payload: DragPayload) {
        val (next, result) = when (payload) {
            is DragPayload.AugmentPayload -> draft.value.add(payload.augment)
            is DragPayload.ItemPayload -> draft.value.addItem(payload.item)
        }
        draft.value = next
        view.performHapticFeedback(
            when {
                result == CustomDraft.AddResult.Added -> HapticFeedbackConstants.CONTEXT_CLICK
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.REJECT
                else -> HapticFeedbackConstants.LONG_PRESS
            },
        )
    }

    companion object {
        /** 좌:우 = 6.5:4.5 → 합 11. 드롭 판정 경계도 이 비율에서 나온다. */
        const val LEFT_RATIO = 6.5f / 11f
        /** 손가락을 따라다니는 고스트 크기. 카드 원본은 오른쪽 패널을 통째로 가린다. */
        val GHOST_SIZE = 64.dp
        /** 롱프레스 후 드래그 시작 — 짧으면 스크롤이 드래그로 오인되고, 길면 굼뜨다. */
        const val LONG_PRESS_MS = 180L

        fun leftWidth(bodyWidth: Float) = (bodyWidth * LEFT_RATIO).roundToInt()
    }
}

/** 화면이 들고 있는 드래프트 상태를 넘긴다: `val draft = remember { mutableStateOf(CustomDraft(id)) }` */
@Composable
fun rememberPickDrag(draft: MutableState<CustomDraft>): PickDrag {
    val view = LocalView.current
    return remember(draft, view) { PickDrag(draft, view) }
}

/**
 * 셀을 끌 수 있게 한다(RN `DragCell` = `Pan.activateAfterLongPress(180)`). [enabled]가 false(빠른 모드·담김)면 아무것도 얹지 않는다.
 * - 180ms 전에 터치 슬롭 넘게 움직이거나 떼면 포기 — 그리드 스크롤이 가져간다(짧은 스와이프 = 스크롤).
 * - 시작된 뒤엔 이동을 소비해 그리드가 같이 흐르지 않는다(RN `blocksExternalGesture`).
 * - 셀이 사라지면(재활용·화면 닫힘) 취소로 끝낸다 — 고스트가 남지 않는다.
 *   ponytail: 시스템 취소(ACTION_CANCEL)도 Compose는 손 뗌으로 주므로 경계 오른쪽이면 담긴다. 문제가 되면 여기서 구분.
 */
@Composable
fun Modifier.dragCell(payload: DragPayload, enabled: Boolean, drag: PickDrag): Modifier {
    if (!enabled) return this
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return onGloballyPositioned { coords[0] = it }.pointerInput(payload.id) {
        fun root(p: Offset) = coords[0]?.takeIf { it.isAttached }?.localToRoot(p) ?: p
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slop = viewConfiguration.touchSlop
            val gaveUp = withTimeoutOrNull(PickDrag.LONG_PRESS_MS) {
                while (true) {
                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    if (c == null || !c.pressed || c.isConsumed || (c.position - down.position).getDistance() > slop) return@withTimeoutOrNull true
                }
                @Suppress("UNREACHABLE_CODE") false
            }
            if (gaveUp != null) return@awaitEachGesture

            var last = down.position
            drag.start(payload, root(last))
            var released = false
            try {
                while (true) {
                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    last = c.position
                    c.consume()
                    if (!c.pressed) {
                        released = true
                        break
                    }
                    drag.move(root(last))
                }
            } finally {
                drag.end(payload, if (released) root(last).x else null)
            }
        }
    }
}

/** 손가락을 따라다니는 64 타일. 화면 맨 위(전체를 덮는 겹침)에 둔다. 표시/숨김은 즉시. 터치는 받지 않는다. */
@Composable
fun PickGhost(drag: PickDrag, modifier: Modifier = Modifier) {
    val data = LocalGameData.current
    val origin = remember { FloatArray(2) }
    Box(modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); origin[0] = p.x; origin[1] = p.y }) {
        val payload = drag.dragged ?: return@Box
        Box(
            Modifier
                .offset {
                    val half = PickDrag.GHOST_SIZE.toPx() / 2
                    IntOffset((drag.location.x - origin[0] - half).roundToInt(), (drag.location.y - origin[1] - half).roundToInt())
                }
                .size(PickDrag.GHOST_SIZE)
                .graphicsLayer { alpha = 0.9f; scaleX = 1.05f; scaleY = 1.05f },
        ) {
            when (payload) {
                is DragPayload.AugmentPayload -> AugmentTile(payload.augment.iconPath, payload.augment.rarity, PickDrag.GHOST_SIZE)
                is DragPayload.ItemPayload -> RemoteImage(
                    data.cdn.itemImageUrl(payload.item.imageKey),
                    Modifier.clip(Radius.shape(Radius.sm)),
                    size = PickDrag.GHOST_SIZE,
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}
