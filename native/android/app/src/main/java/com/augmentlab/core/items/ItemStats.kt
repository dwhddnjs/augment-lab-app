package com.augmentlab.core.items

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.ChampionStats
import com.augmentlab.core.data.Item
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

// 아이템 스탯 합산·표시 (RN `src/features/items/stats.ts`). spec/data.md §6.

/** 표시 항목. **선언 순서 = 표시 순서**(RN `STAT_DISPLAY_ORDER`). `core` = 0이어도 표시. 이름이 곧 RN 키다. */
@Suppress("EnumEntryName")
enum class StatKey(val ko: String, val en: String, val unit: String? = null, val core: Boolean = false, val decimals: Int = 0) {
    hp("체력", "Health", core = true),
    hpregen("체력 재생", "Health Regen", core = true, decimals = 1),
    mp("마나", "Mana", core = true),
    mpregen("마나 재생", "Mana Regen", core = true, decimals = 1),
    attackdamage("공격력", "Attack Damage", core = true),
    abilitypower("주문력", "Ability Power", core = true),
    armor("방어력", "Armor", core = true),
    spellblock("마법 저항력", "Magic Resist", core = true),
    attackspeed("공격 속도", "Attack Speed", core = true, decimals = 3),
    abilityhaste("스킬 가속", "Ability Haste", core = true),
    crit("치명타 확률", "Crit Chance", unit = "%", core = true, decimals = 1),
    movespeed("이동 속도", "Move Speed", core = true),
    attackrange("사거리", "Attack Range", core = true),
    critdamage("치명타 피해량", "Crit Damage", unit = "%", decimals = 1),
    lethality("물리 관통력", "Lethality"),
    armorpen("방어구 관통력", "Armor Pen", unit = "%", decimals = 1),
    magicpenFlat("마법 관통력", "Magic Pen"),
    magicpenPercent("마법 관통력(%)", "Magic Pen (%)", unit = "%", decimals = 1),
    lifesteal("생명력 흡수", "Life Steal", unit = "%", decimals = 1),
    omnivamp("모든 피해 흡혈", "Omnivamp", unit = "%", decimals = 1),
    tenacity("강인함", "Tenacity", unit = "%", decimals = 1),
    healshield("회복 및 보호막", "Heal & Shield", unit = "%", decimals = 1),
    adaptive("적응형 능력치", "Adaptive Force");

    fun label(locale: AppLocale): String = if (locale == AppLocale.ko) ko else en
}

/** `added` = 아이템으로 더해진 양 */
data class StatValue(val base: Double, val added: Double, val total: Double)

private fun sv(base: Double, total: Double) = StatValue(base, total - base, total)

/** 챔피언 레벨 1 기본 스탯 + 아이템 스탯. 비율 키(0.4 = 40%) 중 % 표시 항목은 ×100으로 돌려준다. */
fun computeStats(base: ChampionStats, items: List<Map<String, Double>>): Map<StatKey, StatValue> {
    // RN과 같은 합산 순서(아이템 순서대로 0부터 더함) — 부동소수점 끝자리까지 맞춘다
    fun sum(k: String) = items.fold(0.0) { acc, m -> acc + (m[k] ?: 0.0) }
    return mapOf(
        StatKey.hp to sv(base.hp, base.hp + sum("hp")),
        StatKey.hpregen to sv(base.hpregen, base.hpregen * (1 + sum("hpregen"))),
        StatKey.mp to sv(base.mp, base.mp + sum("mp")),
        StatKey.mpregen to sv(base.mpregen, base.mpregen * (1 + sum("mpregen"))),
        StatKey.attackdamage to sv(base.attackdamage, base.attackdamage + sum("attackdamage")),
        StatKey.abilitypower to sv(0.0, sum("abilitypower")),
        StatKey.armor to sv(base.armor, base.armor + sum("armor")),
        StatKey.spellblock to sv(base.spellblock, base.spellblock + sum("spellblock")),
        StatKey.attackspeed to sv(base.attackspeed, base.attackspeed * (1 + sum("attackspeed"))),
        StatKey.abilityhaste to sv(0.0, sum("abilityhaste")),
        StatKey.crit to sv(0.0, min(100.0, base.crit + sum("crit") * 100)),
        StatKey.movespeed to sv(base.movespeed, (base.movespeed + sum("movespeedFlat")) * (1 + sum("movespeedPercent"))),
        StatKey.attackrange to sv(base.attackrange, base.attackrange),
        StatKey.critdamage to sv(0.0, sum("critdamage") * 100),
        StatKey.lethality to sv(0.0, sum("lethality")),
        StatKey.armorpen to sv(0.0, sum("armorpen") * 100),
        StatKey.magicpenFlat to sv(0.0, sum("magicpenFlat")),
        StatKey.magicpenPercent to sv(0.0, sum("magicpenPercent") * 100),
        StatKey.lifesteal to sv(0.0, sum("lifesteal") * 100),
        StatKey.omnivamp to sv(0.0, sum("omnivamp") * 100),
        StatKey.tenacity to sv(0.0, sum("tenacity") * 100),
        StatKey.healshield to sv(0.0, sum("healshield") * 100),
        StatKey.adaptive to sv(0.0, sum("adaptive")),
    )
}

/** % 로 표기하는 비율 키(0.4 = 40%) */
private val ratioKeys = setOf(
    "attackspeed", "movespeedPercent", "hpregen", "mpregen", "crit", "critdamage",
    "armorpen", "magicpenPercent", "lifesteal", "omnivamp", "tenacity", "healshield",
)

/** 아이템 한 개 스탯 요약 "체력 250 · 공격력 20" — 빌드 상세 아이템 행 설명. 순서 = 원본 JSON 키 순서(`Item.stats`가 보존). */
fun formatItemStats(item: Item, locale: AppLocale): String = formatItemStats(item.stats, locale)

fun formatItemStats(stats: Map<String, Double>, locale: AppLocale): String =
    stats.mapNotNull { (key, value) ->
        if (value == 0.0) return@mapNotNull null
        val alias = if (key == "movespeedFlat" || key == "movespeedPercent") "movespeed" else key
        val meta = StatKey.entries.firstOrNull { it.name == alias } ?: return@mapNotNull null
        val ratio = key in ratioKeys
        "${meta.label(locale)} ${jsNumber(jsToFixed1(if (ratio) value * 100 else value))}${if (ratio) "%" else ""}"
    }.joinToString(" · ")

/** JS `parseFloat(v.toFixed(1))` — 이진값 그대로 반올림한다(1.45 → 1.4). */
internal fun jsToFixed1(v: Double): Double = BigDecimal(v).setScale(1, RoundingMode.HALF_UP).toDouble()

/** JS 숫자 → 문자열(정수면 소수점 없이) */
internal fun jsNumber(v: Double): String = if (v == floor(v) && abs(v) < 1e15) v.toLong().toString() else v.toString()
