package com.augmentlab.feature.aram.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.headliner.HeadlinerAssets
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val L = L10n(ko = mapOf("reroll" to "리롤"), en = mapOf("reroll" to "Reroll"))

private val SIZE = 36.dp
private val ICON = 18.dp
/** 버튼 자리(SIZE)보다 크게 그려도 자리는 그대로라 카드 줄 레이아웃이 바뀌지 않는다. */
private val HACKED_ART_SIZE = 50.dp
/** 번쩍임은 빠르게 오르고 천천히 식어야 형광등 깜빡임이 아니라 빛나는 것처럼 보인다(한 주기 1300ms). */
private const val FLASH_IN_MS = 140
private const val FLASH_OUT_MS = 460
private const val FLASH_REST_MS = 700L
private const val FLASH_SCALE = 0.14f
private const val DISABLED_ALPHA = 0.35f
private const val PRESSED_ALPHA = 0.65f

/**
 * 카드 아래 원형 리롤 버튼 (RN `reroll-button.tsx`). spec design-system §2.5·§3.5.
 * 카드당 1회 — 쓰면([used]) 가라앉은 표면 + 흐린 아이콘으로 잠긴다. 픽 연출 중([disabled])엔 안 쓴 버튼도 0.35로 흐려진다.
 * [hacked](커맨드 라인 해킹 리롤)면 원형 대신 금색 그림이 버튼이 되고 주기적으로 번쩍이며 살짝 커졌다 돌아온다.
 * 그림 자체가 금색이라 "애니메이션 삭제"로 번쩍임이 빠져도 구분된다. 라이트 모드는 그림자를 깐 그림.
 */
@Composable
fun RerollButton(used: Boolean, hacked: Boolean, disabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val locked = used || disabled
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val label = L.t()("reroll")

    if (hacked && !used) {
        val glowing = !locked && !reducedMotion()
        val flash = remember { Animatable(0f) }
        LaunchedEffect(glowing) {
            if (!glowing) return@LaunchedEffect flash.snapTo(0f)
            withContext(RealTime) {
                while (true) {
                    flash.animateTo(1f, tween(FLASH_IN_MS, easing = RnEasing.outQuad))
                    flash.animateTo(0f, tween(FLASH_OUT_MS, easing = RnEasing.outCubic))
                    delay(FLASH_REST_MS)
                }
            }
        }
        val art = HeadlinerAssets.CommandLineReroll
        Box(modifier.size(SIZE), contentAlignment = Alignment.Center) {
            Box(
                Modifier.requiredSize(HACKED_ART_SIZE)
                    .graphicsLayer {
                        val s = 1 + flash.value * FLASH_SCALE
                        scaleX = s
                        scaleY = s
                    }
                    .alpha(if (disabled) DISABLED_ALPHA else if (pressed) PRESSED_ALPHA else 1f)
                    .clickable(source, indication = null, enabled = !locked, role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = label },
            ) {
                Image(painterResource(if (palette.isDark) art.icon else art.lightIcon), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                Image(painterResource(art.flash), null, Modifier.fillMaxSize().alpha(flash.value), contentScale = ContentScale.Fit)
            }
        }
        return
    }

    Box(
        modifier
            .size(SIZE)
            .alpha(if (disabled && !used) DISABLED_ALPHA else if (pressed) PRESSED_ALPHA else 1f)
            .background(if (used) palette.surface.sunken else palette.surface.raised, CircleShape)
            .border(1.dp, if (used) palette.border.subtle else palette.border.strong, CircleShape)
            .clickable(source, indication = null, enabled = !locked, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Mci("refresh"), ICON, tint = if (used) palette.text.disabled else palette.text.primary)
    }
}
