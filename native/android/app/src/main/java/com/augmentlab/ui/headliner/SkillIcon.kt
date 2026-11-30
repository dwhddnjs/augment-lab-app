package com.augmentlab.ui.headliner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.ChampionSpell
import com.augmentlab.core.data.ChampionSpells
import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.rnText
import kotlin.math.roundToInt

/** `spells[SkillKey.Q]` — 펜타킬 스킬 카드(A-25a)도 쓴다. 승격 후보: core/data/Models.kt */
operator fun ChampionSpells.get(key: SkillKey): ChampionSpell = when (key) {
    SkillKey.Q -> q
    SkillKey.W -> w
    SkillKey.E -> e
    SkillKey.R -> r
}

/**
 * 챔피언 스킬 아이콘 + Q/W/E/R 키 배지 (RN `headliners/components/skill-icon.tsx`).
 * 이미지가 없거나 실패해도 어느 스킬인지는 읽힌다. 배지는 오른쪽 아래로 [Spacing.one]만큼 삐져나온다.
 * 배지 글자는 글자 크기 설정을 따르지 않는다.
 */
@Composable
fun SkillIcon(spell: ChampionSpell?, skill: SkillKey, size: Dp, modifier: Modifier = Modifier) {
    val badge = (size.value * 0.42f).roundToInt()
    val keySize = (badge * 0.6f).roundToInt().toFloat()
    val md = Radius.shape(Radius.md)
    val sm = Radius.shape(Radius.sm)
    Box(modifier.size(size).background(HeroOverlay.cardBase, md)) {
        if (spell != null) {
            RemoteImage(LocalGameData.current.cdn.spellImageUrl(spell.image), Modifier.clip(md), size = size, contentDescription = spell.name)
        }
        Box(
            Modifier.align(Alignment.BottomEnd).offset(Spacing.one, Spacing.one).size(badge.dp)
                .background(HeroOverlay.cardBase, sm).border(1.dp, HeroOverlay.textSecondary, sm),
            contentAlignment = Alignment.Center,
        ) {
            Text(skill.id.uppercase(), style = rnText(keySize, keySize, FontWeight.ExtraBold, scales = false), color = HeroOverlay.textPrimary)
        }
    }
}
