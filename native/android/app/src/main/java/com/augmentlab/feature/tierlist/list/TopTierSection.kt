package com.augmentlab.feature.tierlist.list

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.AppTab
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.data.Tier
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.common.MoreLink
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TierColors
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText

// RN `features/tierlist/components/top-tier-section.tsx`. 홈(A-20)이 본문 좌우 16 여백 안에 그대로 넣는다.

private val L = L10n(
    ko = mapOf("title" to "지금 S티어", "more" to "티어리스트"),
    en = mapOf("title" to "S Tier Now", "more" to "Tier List"),
)

private val Avatar = 56.dp
private val AvatarBorder = 2.dp
/** 한 칸 폭 — 아바타에 이름 말줄임 여유만 더한다. 칸 사이는 Spacing.one만 벌어진다. */
private val ItemWidth = Avatar + Spacing.two

/** 홈 "지금 S티어" 줄. S티어 전원을 소스 순서(동티어 승률순)로 가로로 넘긴다. */
@Composable
fun TopTierSection(modifier: Modifier = Modifier) {
    val router = LocalRouter.current
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val top = data.tierlist.aram.filter { it.tier == Tier.S }.mapNotNull { row -> data.championsByKey[row.key]?.let { row to it } }
    val sColor = TierColors.color(Tier.S, p.isDark)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.double)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(
                t("title"), Modifier.alignByBaseline(), color = p.text.primary,
                style = rnText(TypeStyle.Heading).copy(fontWeight = FontWeight.ExtraBold),
            )
            MoreLink(t("more"), Modifier.alignByBaseline()) { router.selectTab(AppTab.Tierlist) }
        }
        // 최근 빌드 캐러셀처럼 화면 끝까지 넘어가게 본문 여백(16)만큼 바깥으로 뺀다
        LazyRow(
            Modifier.bleed(Spacing.three),
            contentPadding = PaddingValues(horizontal = Spacing.three),
            horizontalArrangement = Arrangement.spacedBy(Spacing.one),
        ) {
            items(top, key = { it.first.key }) { (row, champion) ->
                Column(
                    Modifier
                        .width(ItemWidth)
                        .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                            router.presentTierlistChampion(row.key)
                        },
                    verticalArrangement = Arrangement.spacedBy(Spacing.one + Spacing.half),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RemoteImage(
                        data.cdn.championSquareUrl(champion.imageKey),
                        Modifier.clip(CircleShape).border(AvatarBorder, sColor, CircleShape),
                        size = Avatar,
                    )
                    Text(champion.name, color = p.text.secondary, style = rnText(TypeStyle.Caption), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** RN 음수 margin: 부모 폭보다 좌우 [by]만큼 넓게 잡고 그만큼 왼쪽으로 민다. */
private fun Modifier.bleed(by: androidx.compose.ui.unit.Dp) = layout { measurable, constraints ->
    val extra = if (constraints.hasBoundedWidth) (by * 2).roundToPx() else 0
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
}
