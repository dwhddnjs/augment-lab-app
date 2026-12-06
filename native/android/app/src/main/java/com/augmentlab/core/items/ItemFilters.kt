package com.augmentlab.core.items

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Item

// 아이템 역할 필터 (RN `src/features/items/item-filters.ts`). 판정 규칙을 그대로 옮겼다.

class ItemFilter private constructor(
    val id: String,
    val ko: String,
    val en: String,
    val icon: Icon,
    private val rule: (Item) -> Boolean,
) {
    sealed interface Icon {
        /** MaterialCommunityIcons 글리프 이름 */
        data class Mci(val name: String) : Icon
        /** CDragon 역할 아이콘(`Cdn.championClassIconUrl`) */
        data class ClassTag(val tag: String) : Icon
    }

    fun label(locale: AppLocale): String = if (locale == AppLocale.ko) ko else en
    fun matches(item: Item): Boolean = rule(item)

    companion object {
        /** 표시 순서: 전체 · 전사 · 원거리딜러 · 암살자 · 마법사 · 탱커 · 서포터 · 신발 */
        val all: List<ItemFilter> = listOf(
            ItemFilter("all", "전체", "All", Icon.Mci("apps")) { true },
            ItemFilter("fighter", "전사", "Fighter", Icon.ClassTag("Fighter")) { i ->
                inCategory(i, "fighter") {
                    i.has("Damage") && (i.has("Health") || i.has("LifeSteal") || i.has("Mana") || i.has("Armor")) &&
                        !i.has("CriticalStrike") && !i.has("SpellDamage") && !i.has("Aura") && !i.has("Boots")
                }
            },
            ItemFilter("marksman", "원거리딜러", "Marksman", Icon.ClassTag("Marksman")) { i ->
                inCategory(i, "marksman") { i.has("CriticalStrike") && !i.has("Boots") }
            },
            ItemFilter("assassin", "암살자", "Assassin", Icon.ClassTag("Assassin")) { i ->
                inCategory(i, "assassin") {
                    i.has("ArmorPenetration") && !i.has("CriticalStrike") && !i.has("Health") && !i.has("SpellDamage") && !i.has("Boots")
                }
            },
            ItemFilter("mage", "마법사", "Mage", Icon.ClassTag("Mage")) { i ->
                inCategory(i, "mage") { (i.has("SpellDamage") || i.has("MagicPenetration")) && !i.has("Boots") }
            },
            ItemFilter("tank", "탱커", "Tank", Icon.ClassTag("Tank")) { i ->
                inCategory(i, "tank") {
                    !i.has("Damage") && !i.has("CriticalStrike") && !i.has("SpellDamage") && !i.has("ArmorPenetration") && !i.has("Boots") &&
                        (i.has("Armor") || i.has("SpellBlock") || i.has("Tenacity") || i.has("HealthRegen"))
                }
            },
            ItemFilter("support", "서포터", "Support", Icon.ClassTag("Support")) { i ->
                inCategory(i, "support") {
                    !i.has("Boots") && (i.has("Aura") || i.has("SpellVamp") || i.has("GoldPer") ||
                        (i.has("ManaRegen") && !i.has("Damage") && !i.has("SpellDamage")))
                }
            },
            ItemFilter("boots", "신발", "Boots", Icon.Mci("shoe-sneaker")) { i ->
                inCategory(i, "boots") { i.has("Boots") }
            },
        )
    }
}

private fun Item.has(tag: String) = tag in tags

/** 신발은 '전체'·'신발' 탭에만. 오버라이드 표가 태그 판정보다 우선한다. */
private inline fun inCategory(item: Item, key: String, tagFallback: () -> Boolean): Boolean {
    if (key != "boots" && key != "all" && item.has("Boots")) return false
    itemCategoryOverrides[item.id]?.let { return key in it }
    if (key == "boots") return item.has("Boots")
    return tagFallback()
}

/** 태그만으로는 역할이 틀리게 잡히는 아이템 32개 (RN `ITEM_CATEGORIES`) */
internal val itemCategoryOverrides: Map<String, List<String>> = mapOf(
    "2065" to listOf("support"), "2517" to listOf("fighter"), "2524" to listOf("support"), "3050" to listOf("support"),
    "3068" to listOf("tank"), "3072" to listOf("marksman"), "3087" to listOf("marksman"), "3091" to listOf("fighter"),
    "3107" to listOf("support"), "3109" to listOf("support"), "3110" to listOf("tank"), "3139" to listOf("marksman"),
    "3146" to listOf("mage"), "3156" to listOf("fighter"), "3190" to listOf("support"), "3222" to listOf("support"),
    "3302" to listOf("marksman"), "3504" to listOf("support"), "3814" to listOf("assassin"), "4005" to listOf("support"),
    "4633" to listOf("mage"), "4646" to listOf("mage"), "6616" to listOf("support"), "6617" to listOf("support"),
    "6620" to listOf("support"), "6621" to listOf("support"), "6664" to listOf("tank"), "6672" to listOf("marksman"),
    "6692" to listOf("fighter"), "6697" to listOf("assassin"), "3119" to listOf("tank"), "3124" to listOf("marksman"),
)
