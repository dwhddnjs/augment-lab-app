package com.augmentlab.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.core.data.Rarity
import com.augmentlab.infra.images.AugmentImage
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import kotlin.math.roundToInt

/**
 * 증강 아이콘 타일 (RN `augment-tile.tsx`) — 빌드 카드·상세·커스텀. spec/design-system.md §2.8.
 * 희귀도 테두리 1 + 아이콘(0.75×). 아이콘은 어두운 배경 자산이라 모드와 무관하게 어두운 타일·다크 팔레트 색을 쓴다.
 *
 * @param background 기본은 히어로 카드용 반투명 scrim(어두운 이미지 위 전제). 밝은 시트 위에선 불투명 어두운 톤을 넘긴다.
 */
@Composable
fun AugmentTile(iconPath: String, rarity: Rarity, size: Dp, modifier: Modifier = Modifier, background: Color = HeroOverlay.tileBg) {
    val tint = RarityColors.color(rarity, dark = true)
    val shape = Radius.shape(Radius.md)
    Box(
        modifier.size(size).background(background, shape).border(1.dp, tint, shape),
        contentAlignment = Alignment.Center,
    ) {
        AugmentImage(
            iconPath = iconPath,
            size = (size.value * 0.75f).roundToInt().dp,
            tint = tint,
            fallbackGlyph = Mci(RarityColors.glyph(rarity)),
            fallbackRatio = 0.8f, // 이미지(0.75)의 0.8 = 타일의 0.6
        )
    }
}

@Preview(name = "타일 3종")
@Composable
private fun AugmentTilePreview() {
    Row(Modifier.background(HeroOverlay.cardBase).padding(Spacing.four), horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
        Rarity.entries.forEach { AugmentTile("", it, 44.dp) }
    }
}
