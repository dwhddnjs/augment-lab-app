package com.augmentlab.ui.items

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.ChampionStats
import com.augmentlab.core.data.GameData
import com.augmentlab.core.items.StatKey
import com.augmentlab.core.items.StatValue
import com.augmentlab.core.items.computeStats
import com.augmentlab.core.items.jsNumber
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.surfaceBackground
import com.augmentlab.ui.surface.GlassSurface
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.floor

/**
 * 챔피언 레벨 1 기본 스탯 + 아이템 합산 스탯 행 (RN `items/components/item-stat-panel.tsx`, spec data.md §6).
 * 핵심 13개는 항상(마나류는 마나 없는 챔피언이면 숨김), 나머지는 값이 있을 때만. 아이템으로 더해진 양은 "총합 (+추가분)".
 * @param itemStats 담은 아이템들의 `Item.stats`
 * @param seeThrough 유리 시트 안에 놓일 때 뒤를 비추는 덮개 색([GlassSurface] 참고)
 */
@Composable
fun ItemStatPanel(baseStats: ChampionStats, itemStats: List<Map<String, Double>>, modifier: Modifier = Modifier, seeThrough: Color? = null) {
    val p = LocalPalette.current
    val locale = LocalAppSettings.current.locale
    val computed = computeStats(baseStats, itemStats)
    val shape = RoundedCornerShape(Radius.lg)
    GlassSurface(modifier.border(1.dp, p.border.subtle, shape), shape, seeThrough = seeThrough) {
        // RN: 테두리 1 안쪽에 padding 8
        Column(Modifier.fillMaxWidth().padding(Spacing.two + 1.dp), verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
            StatKey.entries.forEach { key ->
                val v = computed.getValue(key)
                if (!isVisible(key, v)) return@forEach
                // 폭을 채워야 이름 ↔ 값이 양 끝으로 갈린다(A-41: 안 채우면 붙어서 그려졌다)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Spacing.half),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        key.label(locale), Modifier.weight(1f, fill = false), color = p.text.secondary,
                        style = rnText(TypeStyle.Caption), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildAnnotatedString {
                            append(formatNumber(v.total, key.decimals) + (key.unit ?: ""))
                            if (v.added > 0) withStyle(SpanStyle(color = p.accent.default)) { append(" (${addedText(key, v)})") }
                        },
                        color = p.text.primary, style = rnText(TypeStyle.Caption),
                    )
                }
            }
        }
    }
}

internal fun isVisible(key: StatKey, v: StatValue): Boolean {
    if ((key == StatKey.mp || key == StatKey.mpregen) && v.total == 0.0) return false
    return key.core || v.total != 0.0 || v.added != 0.0
}

/** 공격 속도는 총합을 절대값으로, 추가분은 아이템 % 증가율로(added = base × Σ% 이므로 added/base = Σ%). */
private fun addedText(key: StatKey, v: StatValue): String =
    if (key == StatKey.attackspeed && v.base > 0) "+${formatNumber(v.added / v.base * 100, 0)}%"
    else "+${formatNumber(v.added, key.decimals)}${key.unit ?: ""}"

/** RN `formatNumber`: 0자리면 `Math.round`(floor(x + 0.5)), 아니면 `parseFloat(v.toFixed(d))`(정확한 십진 전개 반올림). */
internal fun formatNumber(value: Double, decimals: Int): String =
    if (decimals == 0) floor(value + 0.5).toLong().toString()
    else jsNumber(BigDecimal(value).setScale(decimals, RoundingMode.HALF_UP).toDouble())

@Preview(name = "징크스 + 3031·3006·3046 / 가렌 빈 빌드", widthDp = 420)
@Composable
private fun ItemStatPanelPreview() {
    val assets = LocalContext.current.assets
    val data = GameData(AppLocale.ko) { f -> assets.open("data/$f").bufferedReader().use { it.readText() } }
    val items = listOf("3031", "3006", "3046").mapNotNull { data.itemsById[it]?.stats }
    ProvideAppSettings(AppSettings(MemoryKeyValueStore())) {
        Row(Modifier.surfaceBackground().padding(Spacing.three), horizontalArrangement = Arrangement.spacedBy(Spacing.three)) {
            ItemStatPanel(data.championsById.getValue("Jinx").stats, items, Modifier.width(180.dp))
            ItemStatPanel(data.championsById.getValue("Garen").stats, emptyList(), Modifier.width(180.dp))
        }
    }
}
