package com.augmentlab.feature.aram.cards

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.augmentlab.ui.cards.CardLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 카드가 나가는 방식 (RN `CardExitMode`) */
enum class CardExitMode { None, Picked, Unchosen, Reroll }

/** 갓 그려진 카드가 들어오는 방식 — 새 라운드는 Flip, 리롤 교체분은 Fade (RN `CardEntryMode`) */
enum class CardEntryMode { Flip, Fade }

/** Reanimated 곡선 그대로. 승격 후보: A-26 헤드라이너 등장 연출도 같은 곡선을 쓴다 → `ui/design`. */
internal object RnEasing {
    val inOutQuad = Easing { t -> if (t < 0.5f) 2 * t * t else 1 - 2 * (1 - t) * (1 - t) }
    val outQuad = Easing { t -> 1 - (1 - t) * (1 - t) }
    val outCubic = Easing { t -> 1 - (1 - t) * (1 - t) * (1 - t) }
}

/**
 * 시스템 애니메이션 배율을 무시한다(RN `ReduceMotion.Never` — Reanimated는 배율을 따르지 않는다).
 * Compose는 개발자 옵션의 배율·"애니메이션 삭제"를 따라 0이면 끝값으로 튄다.
 */
internal object RealTime : MotionDurationScale {
    override val scaleFactor = 1f
}

/** RN `useReducedMotion` — Android는 "애니메이션 삭제"(배율 0)가 그 설정이다(RN Android와 같은 판정). */
@Composable
internal fun reducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** 카드 나감 연출 길이 — 이 뒤에 실제 상태가 바뀐다. */
private const val PICK_MS = 380L
private const val REROLL_MS = 220L

/**
 * 카드 [count]장(보통 3, 마에스트로 4)의 선택·리롤 연출 상태 (RN `useCardPickAnim`). [rememberCardPickAnim]으로 만든다.
 * - [pick]: 고른 카드 바운스 + 나머지 사라짐 → 380ms 뒤 commit, 다음 카드는 Flip
 * - [reroll]: 대상 카드 사라짐 → 220ms 뒤 swap, 그 칸만 Fade로 다시 들어온다
 * 카드는 `key(anim.roundKey, 카드 id) { … }` 안에 그려야 라운드마다 새로 만들어져 Flip이 돈다.
 * 화면을 떠나면 타이머가 함께 끊긴다(컴포지션 스코프) — RN은 unmount 정리로 했다.
 */
class CardPickAnim internal constructor(private val count: Int, private val scope: CoroutineScope) {
    var exitModes by mutableStateOf(List(count) { CardExitMode.None })
        private set
    var entryModes by mutableStateOf(List(count) { CardEntryMode.Flip })
        private set
    /** 카드를 흐리게 하는 렌더용 값. 중복 입력 차단은 [busy]가 한다(같은 프레임 두 손가락 탭). */
    var animating by mutableStateOf(false)
        private set
    /** 라운드·step 전환 때 카드를 새로 만들게 하는 키 */
    var roundKey by mutableIntStateOf(0)
        private set

    private var busy = false

    /**
     * 선택. [commit]이 true(화면을 떠남)면 고른 모습 그대로 멈춘다 — 다음 화면이 덮는 동안 카드를 다시 돌리면
     * 다음 라운드가 시작되는 것처럼 보인다. busy도 풀지 않아 더 누를 수 없다.
     */
    fun pick(index: Int, commit: () -> Boolean) {
        if (busy) return
        busy = true
        animating = true
        exitModes = List(count) { if (it == index) CardExitMode.Picked else CardExitMode.Unchosen }
        scope.launch {
            delay(PICK_MS)
            if (commit()) return@launch
            busy = false
            exitModes = List(count) { CardExitMode.None }
            entryModes = List(count) { CardEntryMode.Flip }
            roundKey++
            animating = false
        }
    }

    /** 리롤 — 대상 칸만 바꾸고, 그 칸은 Flip 대신 Fade로 돌아온다. */
    fun reroll(index: Int, swap: () -> Unit) {
        if (busy) return
        busy = true
        animating = true
        exitModes = List(count) { if (it == index) CardExitMode.Reroll else CardExitMode.None }
        scope.launch {
            delay(REROLL_MS)
            busy = false
            entryModes = entryModes.mapIndexed { i, m -> if (i == index) CardEntryMode.Fade else m }
            swap()
            exitModes = List(count) { CardExitMode.None }
            animating = false
        }
    }
}

@Composable
fun rememberCardPickAnim(count: Int): CardPickAnim {
    val scope = rememberCoroutineScope()
    return remember(count) { CardPickAnim(count, scope) }
}

/** RN `perspective: 900`(pt). Compose 카메라 거리는 Skia에서 ×72 px가 되므로 900dp = 12.5 × density. */
private const val PERSPECTIVE_DP = 900f
private const val SKIA_UNITS_PER_CAMERA = 72f

/**
 * 카드 한 장의 선택 연출 (RN `pick-card.tsx`). spec design-system §3.5 수치 그대로.
 * 변환 순서 perspective 900 → rotateY → scale. 모두 시스템 배율 무시, "애니메이션 삭제"면 회전만 빼고 Fade로 들어온다.
 * 펼쳐지는 중인 카드(rotateY ≠ 0)는 고를 수 없다 — 앞 연출을 건너뛰려는 연타가 다음 카드를 집어 버린다.
 * 누름 표시는 없다(RN `Pressable` 기본).
 */
@Composable
fun PickCard(
    index: Int,
    exitMode: CardExitMode,
    entryMode: CardEntryMode,
    disabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val flipIn = entryMode == CardEntryMode.Flip && !reducedMotion()
    val opacity = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val rotateY = remember { Animatable(if (flipIn) 90f else 0f) }

    LaunchedEffect(exitMode, index, flipIn) {
        withContext(RealTime) {
            fun go(a: Animatable<Float, *>, to: Float, ms: Int, easing: Easing = RnEasing.inOutQuad) =
                launch { a.animateTo(to, tween(ms, easing = easing)) }
            when (exitMode) {
                CardExitMode.None -> if (flipIn) {
                    // 새 라운드: 카드가 행을 가로질러 차례로 펼쳐진다.
                    opacity.snapTo(0f)
                    scale.snapTo(1f)
                    rotateY.snapTo(90f)
                    delay(index * 90L)
                    go(opacity, 1f, 160)
                    go(rotateY, 0f, 380, RnEasing.outCubic)
                } else {
                    // 리롤 교체분(과 "애니메이션 삭제" 기기의 모든 카드): 빠른 fade + scale-in
                    rotateY.snapTo(0f)
                    opacity.snapTo(0f)
                    scale.snapTo(0.96f)
                    go(opacity, 1f, 200)
                    go(scale, 1f, 240)
                }
                CardExitMode.Picked -> launch {
                    scale.animateTo(1.05f, tween(120, easing = RnEasing.inOutQuad))
                    scale.animateTo(1f, tween(90, easing = RnEasing.inOutQuad))
                }
                CardExitMode.Unchosen -> {
                    go(opacity, 0f, 280)
                    go(scale, 0.94f, 280)
                }
                CardExitMode.Reroll -> {
                    go(opacity, 0f, 200)
                    go(scale, 0.96f, 200)
                }
            }
        }
    }

    Box(
        modifier
            .graphicsLayer {
                alpha = opacity.value
                rotationY = rotateY.value
                scaleX = scale.value
                scaleY = scale.value
                cameraDistance = PERSPECTIVE_DP / SKIA_UNITS_PER_CAMERA * density
            }
            .clickable(interactionSource = null, indication = null, enabled = !disabled) {
                if (rotateY.value == 0f) onClick()
            },
    ) { content() }
}

/**
 * 카드 3장을 가로 가운데로 깐 행 (RN `CardRow`). 여백·간격은 카드 폭 계산(`CardLayout`)과 같은 값.
 * 세로는 가운데가 아니라 위에서 [topOffset] 내린 자리에 고정한다 — 가운데로 두면 카드 밑 표식이 있는 라운드만 카드가 올라간다.
 */
@Composable
fun CardRow(topOffset: Dp, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(start = CardLayout.rowPad, end = CardLayout.rowPad, top = topOffset),
        horizontalArrangement = Arrangement.spacedBy(CardLayout.gap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}
