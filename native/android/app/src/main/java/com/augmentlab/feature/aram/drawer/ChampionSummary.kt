package com.augmentlab.feature.aram.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.championTagLabel
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import kotlin.math.roundToInt

private val L = L10n(
    ko = mapOf("hp" to "체력", "ad" to "공격력", "armor" to "방어력", "mr" to "마저", "ms" to "이속"),
    en = mapOf("hp" to "HP", "ad" to "AD", "armor" to "Armor", "mr" to "MR", "ms" to "MS"),
)

private val ICON = 56.dp
private val STAT_MIN_WIDTH = 56.dp

/** 챔피언 아이콘·이름·역할 + 핵심 스탯 칩(체력·공격력·방어력·마저·이속) (RN `champion-summary.tsx`) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChampionSummary(champion: Champion, modifier: Modifier = Modifier) {
    val data = LocalGameData.current
    val locale = LocalAppSettings.current.locale
    val p = LocalPalette.current
    val t = L.t()
    val s = champion.stats
    val stats = listOf("hp" to s.hp, "ad" to s.attackdamage, "armor" to s.armor, "mr" to s.spellblock, "ms" to s.movespeed)
    val md = Radius.shape(Radius.md)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.three)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.three), verticalAlignment = Alignment.CenterVertically) {
            RemoteImage(
                data.cdn.championSquareUrl(champion.imageKey),
                Modifier.clip(md).border(1.5.dp, p.accent.default, md),
                size = ICON,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
                Text(champion.name, style = rnText(TypeStyle.Heading), maxLines = 1, overflow = TextOverflow.Ellipsis)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.one), verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
                    champion.tags.forEach { tag ->
                        Text(
                            championTagLabel(tag, locale),
                            Modifier.background(p.accent.subtle, CircleShape).padding(horizontal = Spacing.two, vertical = Spacing.half),
                            color = p.accent.default,
                            style = rnText(TypeStyle.Caption),
                        )
                    }
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
            stats.forEach { (key, value) ->
                Column(
                    // RN minWidth는 여백·테두리를 포함한다(Yoga border-box). iOS는 여백 밖이라 72가 됐다.
                    Modifier
                        .defaultMinSize(minWidth = STAT_MIN_WIDTH)
                        .background(p.surface.raised, md)
                        .border(1.dp, p.border.subtle, md)
                        .padding(horizontal = Spacing.two, vertical = Spacing.one),
                    verticalArrangement = Arrangement.spacedBy(Spacing.half),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(t(key), color = p.text.tertiary, style = rnText(TypeStyle.Caption), textAlign = TextAlign.Center)
                    Text(value.roundToInt().toString(), style = rnText(TypeStyle.Label))
                }
            }
        }
    }
}
