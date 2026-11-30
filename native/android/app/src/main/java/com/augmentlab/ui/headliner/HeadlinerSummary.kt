package com.augmentlab.ui.headliner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.HeadlinerRules
import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.core.headliners.StickerId
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.core.storage.BuildHeadliner
import com.augmentlab.core.text.fillFirst
import com.augmentlab.core.text.stripMarks
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText

private val L = L10n(ko = mapOf("headliner" to "헤드라이너"), en = mapOf("headliner" to "Headliner"))

/** 좁은 가로 패널(compact)에선 40 아이콘이 글자 폭을 먹어 설명이 한 줄 더 내려간다. */
private val ICON_NORMAL = 40.dp
private val ICON_COMPACT = 32.dp
private val ANVIL_SIZE = 16.dp
private val STAT_ANVIL_ICON = Cdn.cdragonIconUrl("/lol-game-data/assets/ASSETS/Items/Icons2D/220000_StatAnvil.png")

/**
 * 이번 판 헤드라이너와 그걸로 얻은 것 (RN `headliners/components/headliner-summary.tsx`).
 * 픽 현황 서랍·아이템 패널·빌드 상세가 함께 쓴다. 헤드라이너가 없거나(옛 빌드·커스텀 빌드) 모르는 id면 아무것도 그리지 않는다.
 *
 * @param compact 픽 현황 서랍·아이템 화면처럼 좁은 패널 — 카드 여백과 아이콘을 줄인다
 */
@Composable
fun HeadlinerSummary(headliner: BuildHeadliner?, modifier: Modifier = Modifier, championId: String? = null, compact: Boolean = false) {
    if (headliner == null) return
    val id = HeadlinerId.of(headliner.id) ?: return
    val data = LocalGameData.current
    val palette = LocalPalette.current
    val t = L.t()
    val texts = data.headlinerTexts
    val spells = championId?.let { data.championSpells[it] }
    val entry = texts.headliners[id.id]
    val accent = RarityColors.color(Rarity.Gold, palette.isDark)
    val iconSize = if (compact) ICON_COMPACT else ICON_NORMAL

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
        Text(t("headliner"), style = rnText(TypeStyle.Label), color = palette.text.secondary)

        DetailCardRow(palette.accent.default, entry?.name.orEmpty(), description = entry?.description, compact = compact) {
            HeadlinerLogo(id, iconSize)
        }

        headliner.skills.forEach { skill ->
            val spell = spells?.get(skill)
            DetailCardRow(
                accent,
                listOfNotNull(texts.skills[skill.id], spell?.name).filter { it.isNotEmpty() }.joinToString(" · "),
                description = texts.skillBonusShort,
                compact = compact,
            ) { SkillIcon(spell, skill, iconSize) }
        }

        StickerId.entries.forEach { sticker ->
            val count = headliner.stickers.count { it == sticker.id }
            val text = texts.stickers[sticker.id]
            if (count > 0 && text != null) {
                val aphelios = sticker == StickerId.Aphelios
                DetailCardRow(
                    accent,
                    if (count > 1) "${text.name} ×$count" else text.name,
                    // 색 표기는 카드 위 문구에서만 쓴다
                    description = if (aphelios) fillFirst(texts.anvils, "{n}", HeadlinerRules.anvilCount(headliner.stickers).toString())
                    else stripMarks(text.full),
                    compact = compact,
                    meta = if (aphelios) ({ RemoteImage(STAT_ANVIL_ICON, Modifier.clip(Radius.shape(Radius.sm)), size = ANVIL_SIZE) }) else null,
                ) {
                    Image(
                        painterResource(HeadlinerAssets.stickerPortrait(sticker)), null,
                        Modifier.size(iconSize).background(HeroOverlay.cardBase, CircleShape).clip(CircleShape),
                        alignment = Alignment.TopCenter,
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
    }
}

@Preview(name = "요약", heightDp = 900)
@Composable
private fun HeadlinerSummaryPreview() {
    val assets = LocalContext.current.assets
    val data = GameData(AppLocale.ko) { f -> assets.open("data/$f").bufferedReader().use { it.readText() } }
    ProvideAppSettings(AppSettings(MemoryKeyValueStore())) {
        CompositionLocalProvider(LocalGameData provides data) {
            Column(Modifier.background(LocalPalette.current.surface.base).padding(Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.four)) {
                HeadlinerSummary(BuildHeadliner("pentakill", skills = listOf(SkillKey.Q, SkillKey.R)), championId = "Jhin")
                HeadlinerSummary(BuildHeadliner("heartsteel", stickers = listOf("aphelios", "aphelios", "sett")), compact = true)
                HeadlinerSummary(BuildHeadliner("kda"))
            }
        }
    }
}
