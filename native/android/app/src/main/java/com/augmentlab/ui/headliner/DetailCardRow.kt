package com.augmentlab.ui.headliner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.augmentlab.core.data.Rarity
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.ProvidePalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText

/** RN `borderLeftWidth: 3` */
private val ACCENT_WIDTH = 3.dp

/**
 * 빌드 상세의 공용 카드 행 (RN `components/ui/detail-card-row.tsx`, spec design-system §2.9).
 * 왼쪽 강조 테두리 + 아이콘 슬롯 + 이름(+메타) + 설명. 증강·아이템·헤드라이너가 같은 레이아웃을 쓴다. 도메인 무관.
 *
 * @param accentColor 왼쪽 강조 테두리 색(희귀도 등)
 * @param meta 제목 오른쪽(예: 강화 레벨 별)
 * @param compact 좁은 가로 패널(픽 현황 서랍·아이템 화면) — 안쪽 여백과 간격을 줄인다
 */
@Composable
fun DetailCardRow(
    accentColor: Color,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    compact: Boolean = false,
    meta: (@Composable () -> Unit)? = null,
    icon: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    val pad = if (compact) Spacing.double else Spacing.three
    val line = hairline()
    val shape = Radius.shape(Radius.lg)
    Row(
        modifier
            .background(palette.surface.raised, shape)
            // 왼쪽 3dp: 바깥 모양에서 왼쪽만 3dp 들인 같은 모양을 뺀 초승달 — 가운데 3dp, 모서리를 따라 가늘어진다. hairline 위에 덮는다.
            .drawWithCache {
                val r = CornerRadius(Radius.lg.toPx())
                val outer = Path().apply { addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), r)) }
                val inner = Path().apply { addRoundRect(RoundRect(Rect(ACCENT_WIDTH.toPx(), 0f, size.width, size.height), r)) }
                val crescent = Path.combine(PathOperation.Difference, outer, inner)
                onDrawWithContent {
                    drawContent()
                    drawPath(crescent, accentColor)
                }
            }
            .border(line, palette.border.subtle, shape)
            // RN 테두리는 상자 안쪽에 그려지고 내용은 테두리 두께만큼 더 들어간다.
            .padding(PaddingValues(start = pad + ACCENT_WIDTH, top = pad + line, end = pad + line, bottom = pad + line)),
        horizontalArrangement = Arrangement.spacedBy(pad),
        verticalAlignment = Alignment.Top,
    ) {
        icon()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.one), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title, Modifier.weight(1f, fill = false),
                    style = rnText(TypeStyle.Label).copy(fontWeight = FontWeight.Bold), // RN 700
                    color = palette.text.primary,
                )
                meta?.invoke()
            }
            if (!description.isNullOrEmpty()) {
                Text(description, style = rnText(TypeStyle.Caption), color = palette.text.secondary)
            }
        }
    }
}

@Composable
private fun DetailCardRowSamples() {
    Column(
        Modifier.background(LocalPalette.current.surface.base).padding(Spacing.three),
        verticalArrangement = Arrangement.spacedBy(Spacing.two),
    ) {
        DetailCardRow(
            RarityColors.color(Rarity.Gold, LocalPalette.current.isDark), "골드 증강",
            description = "설명이 두 줄로 넘어가도 아이콘은 위에 붙어 있다. 설명이 두 줄로 넘어가도.",
            meta = { Icon(Mci("star"), 12.dp) },
        ) { androidx.compose.foundation.layout.Box(Modifier.size(40.dp).background(HeroOverlay.cardBase)) }
        DetailCardRow(RarityColors.color(Rarity.Prismatic, LocalPalette.current.isDark), "compact", description = "좁은 패널", compact = true) {
            androidx.compose.foundation.layout.Box(Modifier.size(32.dp).background(HeroOverlay.cardBase))
        }
    }
}

@Preview(name = "행 다크") @Composable private fun RowDark() = ProvidePalette(dark = true) { DetailCardRowSamples() }
@Preview(name = "행 라이트") @Composable private fun RowLight() = ProvidePalette(dark = false) { DetailCardRowSamples() }
