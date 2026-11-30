package com.augmentlab.ui.surface

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role

/** RN 눌림 opacity 표 (spec design-system §3.11). 물결(ripple) 대신 RN처럼 투명도만 바꾼다. */
object PressedOpacity {
    const val BUILD_CARD = 0.92f
    /** StartCard 타일, 챔피언 셀, 폴백 버튼 */
    const val TILE = 0.7f
    const val REROLL = 0.65f
    const val ROW = 0.6f
    const val GLASS_PILL = 0.55f
    const val DELETE_BADGE = 0.5f
    /** 시작 버튼 비활성 */
    const val DISABLED = 0.4f
}

/** 누르는 동안 [opacity]로 흐려지는 클릭(RN `Pressable` + `opacity: pressed ? x : 1`). 물결 없음. */
@Composable
fun Modifier.pressable(
    opacity: Float,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    return alpha(if (pressed) opacity else 1f)
        .clickable(source, indication = null, enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)
}
