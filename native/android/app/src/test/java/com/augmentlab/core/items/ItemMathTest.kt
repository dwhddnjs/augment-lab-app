package com.augmentlab.core.items

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.ChampionStats
import com.augmentlab.core.data.RepoData
import org.junit.Assert.assertEquals
import org.junit.Test

// 기대값은 RN `stats.ts`·`item-filters.ts`를 `npx tsx`로 실행해 뽑은 골든 값이다(2026-12-01, iOS I-02c와 같은 입력·같은 결과).
// 입력을 고정해서 데이터 패치에 흔들리지 않는다.
class ItemMathTest {
    private val base = ChampionStats(
        hp = 650.0, hpperlevel = 114.0, mp = 0.0, mpperlevel = 0.0, movespeed = 345.0, armor = 38.0, armorperlevel = 4.8,
        spellblock = 32.0, spellblockperlevel = 2.05, attackrange = 175.0, hpregen = 3.0, hpregenperlevel = 0.5, mpregen = 0.0,
        mpregenperlevel = 0.0, crit = 0.0, critperlevel = 0.0, attackdamage = 60.0, attackdamageperlevel = 0.0,
        attackspeedperlevel = 2.5, attackspeed = 0.651,
    )

    private val inputs = listOf(
        listOf(mapOf("attackdamage" to 40.0, "attackspeed" to 0.25, "lifesteal" to 0.1), mapOf("crit" to 0.25, "critdamage" to 0.4, "movespeedPercent" to 0.07)),
        listOf(mapOf("hp" to 300.0, "abilityhaste" to 20.0, "movespeedFlat" to 25.0, "hpregen" to 1.0), mapOf("crit" to 0.5), mapOf("crit" to 0.5), mapOf("crit" to 0.5)),
        emptyList(),
    )

    /** 키 → (base, added, total). 나열 안 한 키는 RN 출력이 (0, 0, 0)이다. */
    private val expected: List<Map<String, Triple<Double, Double, Double>>> = listOf(
        mapOf("hp" to t(650.0, 0.0, 650.0), "hpregen" to t(3.0, 0.0, 3.0), "attackdamage" to t(60.0, 40.0, 100.0),
            "armor" to t(38.0, 0.0, 38.0), "spellblock" to t(32.0, 0.0, 32.0),
            "attackspeed" to t(0.651, 0.16274999999999995, 0.81375), "crit" to t(0.0, 25.0, 25.0),
            "movespeed" to t(345.0, 24.150000000000034, 369.15000000000003), "attackrange" to t(175.0, 0.0, 175.0),
            "critdamage" to t(0.0, 40.0, 40.0), "lifesteal" to t(0.0, 10.0, 10.0)),
        mapOf("hp" to t(650.0, 300.0, 950.0), "hpregen" to t(3.0, 3.0, 6.0), "attackdamage" to t(60.0, 0.0, 60.0),
            "armor" to t(38.0, 0.0, 38.0), "spellblock" to t(32.0, 0.0, 32.0), "attackspeed" to t(0.651, 0.0, 0.651),
            "abilityhaste" to t(0.0, 20.0, 20.0), "crit" to t(0.0, 100.0, 100.0), "movespeed" to t(345.0, 25.0, 370.0),
            "attackrange" to t(175.0, 0.0, 175.0)),
        mapOf("hp" to t(650.0, 0.0, 650.0), "hpregen" to t(3.0, 0.0, 3.0), "attackdamage" to t(60.0, 0.0, 60.0),
            "armor" to t(38.0, 0.0, 38.0), "spellblock" to t(32.0, 0.0, 32.0), "attackspeed" to t(0.651, 0.0, 0.651),
            "movespeed" to t(345.0, 0.0, 345.0), "attackrange" to t(175.0, 0.0, 175.0)),
    )

    private fun t(b: Double, a: Double, tot: Double) = Triple(b, a, tot)

    @Test fun displayOrderMatchesRN() {
        assertEquals(
            "hp hpregen mp mpregen attackdamage abilitypower armor spellblock attackspeed abilityhaste crit movespeed attackrange " +
                "critdamage lethality armorpen magicpenFlat magicpenPercent lifesteal omnivamp tenacity healshield adaptive",
            StatKey.entries.joinToString(" ") { it.name },
        )
        assertEquals(13, StatKey.entries.count { it.core })
        assertEquals(StatKey.entries.take(13), StatKey.entries.filter { it.core })
    }

    @Test fun computeStatsMatchesRN() = inputs.zip(expected).forEach { (items, exp) ->
        val got = computeStats(base, items)
        assertEquals(StatKey.entries.size, got.size)
        StatKey.entries.forEach { k ->
            val (b, a, tot) = exp[k.name] ?: t(0.0, 0.0, 0.0)
            assertEquals(k.name, StatValue(b, a, tot), got[k]) // 정확히 같은 Double(RN과 끝자리까지)
        }
    }

    private val formats = listOf(
        Triple(linkedMapOf("attackdamage" to 40.0, "attackspeed" to 0.25, "lifesteal" to 0.1), "공격력 40 · 공격 속도 25% · 생명력 흡수 10%", "Attack Damage 40 · Attack Speed 25% · Life Steal 10%"),
        Triple(linkedMapOf("movespeedFlat" to 25.0), "이동 속도 25", "Move Speed 25"),
        Triple(linkedMapOf("movespeedPercent" to 0.07, "hp" to 250.0), "이동 속도 7% · 체력 250", "Move Speed 7% · Health 250"),
        Triple(linkedMapOf("hpregen" to 1.0, "mpregen" to 0.5), "체력 재생 100% · 마나 재생 50%", "Health Regen 100% · Mana Regen 50%"),
        Triple(linkedMapOf("abilityhaste" to 0.0, "armor" to 30.0), "방어력 30", "Armor 30"),
        Triple(linkedMapOf("crit" to 0.155), "치명타 확률 15.5%", "Crit Chance 15.5%"),
        Triple(linkedMapOf("unknownStat" to 5.0, "magicpenFlat" to 18.0), "마법 관통력 18", "Magic Pen 18"),
        Triple(linkedMapOf("omnivamp" to 0.035), "모든 피해 흡혈 3.5%", "Omnivamp 3.5%"),
    )

    @Test fun formatItemStatsMatchesRN() = formats.forEach { (stats, ko, en) ->
        assertEquals(ko, formatItemStats(stats, AppLocale.ko))
        assertEquals(en, formatItemStats(stats, AppLocale.en))
    }

    /** JS `toFixed` 반올림: 1.45 → "1.4"(이진값 1.4499…). 단순 반올림은 "1.5"가 된다. */
    @Test fun formatRoundsLikeJsToFixed() {
        assertEquals("물리 관통력 1.4", formatItemStats(mapOf("lethality" to 1.45), AppLocale.ko))
        assertEquals("치명타 확률 1.5%", formatItemStats(mapOf("crit" to 0.0145), AppLocale.ko))
    }

    @Test fun formatUsesJsonKeyOrderFromData() {
        val item = RepoData.gameData(AppLocale.ko).itemsById["3153"]!!
        assertEquals("공격력 40 · 공격 속도 25% · 생명력 흡수 10%", formatItemStats(item, AppLocale.ko))
    }

    private val tagged = listOf(
        "2065" to listOf("Health", "Aura"), "9001" to listOf("Damage", "Health"),
        "9002" to listOf("Damage", "Health", "CriticalStrike"), "9003" to listOf("CriticalStrike"),
        "9004" to listOf("ArmorPenetration"), "9005" to listOf("ArmorPenetration", "Health"), "9006" to listOf("SpellDamage"),
        "9007" to listOf("MagicPenetration"), "9008" to listOf("Armor"), "9009" to listOf("HealthRegen", "Damage"),
        "9010" to listOf("Aura"), "9011" to listOf("ManaRegen"), "9012" to listOf("ManaRegen", "Damage"),
        "9013" to listOf("Boots", "Armor"), "3814" to listOf("Damage", "CriticalStrike"), "9014" to listOf("GoldPer", "Damage"),
        "9015" to emptyList(),
    )
    private val filterExpected = mapOf(
        "all" to "2065,9001,9002,9003,9004,9005,9006,9007,9008,9009,9010,9011,9012,9013,3814,9014,9015",
        "fighter" to "9001", "marksman" to "9002,9003", "assassin" to "9004,3814", "mage" to "9006,9007",
        "tank" to "9008", "support" to "2065,9010,9011,9014", "boots" to "9013",
    )

    @Test fun filtersMatchRN() {
        val template = RepoData.gameData(AppLocale.ko).items.first()
        val items = tagged.map { (id, tags) -> template.copy(id = id, tags = tags) }
        assertEquals(listOf("all", "fighter", "marksman", "assassin", "mage", "tank", "support", "boots"), ItemFilter.all.map { it.id })
        ItemFilter.all.forEach { f ->
            assertEquals(f.id, filterExpected[f.id], items.filter(f::matches).joinToString(",") { it.id })
        }
        assertEquals(32, itemCategoryOverrides.size)
        assertEquals("원거리딜러", ItemFilter.all[2].label(AppLocale.ko))
        assertEquals(ItemFilter.Icon.Mci("shoe-sneaker"), ItemFilter.all.last().icon)
    }
}
