package com.augmentlab.core.data

import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 데이터 내용 자체(개수 스냅샷·설명 길이 등)는 계속 `scripts/check-augment-data.mjs`가 지킨다.
// 여기서는 로더가 원본 JSON을 RN 훅과 같은 결과로 바꾸는지를 본다 — 기대값은 원본 JSON에서 따로 다시 계산한다.
class GameDataTest {
    private val ko = RepoData.gameData(AppLocale.ko)
    private val en = RepoData.gameData(AppLocale.en)
    private val both = listOf(ko, en)

    private fun ids(name: String) = RepoData.raw(name).jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content }

    @Test fun loadsEveryFile() = both.forEach { d ->
        assertTrue(d.augments.isNotEmpty() && d.champions.isNotEmpty() && d.items.isNotEmpty())
        assertTrue(d.tierlist.aram.isNotEmpty() && d.tierItemsById.isNotEmpty())
        assertEquals(13, d.headlinerTexts.headliners.size)
        assertEquals(d.champions.size, d.championsById.size)
    }

    @Test fun augmentPoolMatchesRawModes() = both.forEach { d ->
        val raw = RepoData.raw("augments.${d.locale}.json").jsonArray
        val expected = raw.filter { a -> a.jsonObject["modes"]?.jsonArray?.any { it.jsonPrimitive.content == "aram" } == true }
            .map { it.jsonObject["id"]!!.jsonPrimitive.content }
        assertEquals(expected, d.augmentPool.map { it.id })
        assertEquals(raw.size, d.augments.size)
    }

    @Test fun itemPoolKeepsItemOrder() {
        val pool = RepoData.raw("aram-item-ids.json").jsonArray.map { it.jsonPrimitive.content }.toSet()
        assertEquals(ids("items.ko.json").filter { it in pool }, ko.itemPool.map { it.id })
        assertEquals(pool.size, ko.itemPool.size) // aram-item-ids는 전부 items에 있어야 한다
    }

    @Test fun itemStatKeysKeepJsonOrder() = both.forEach { d ->
        val raw = RepoData.raw("items.${d.locale}.json").jsonArray
        assertEquals(raw.map { it.jsonObject["stats"]!!.jsonObject.keys.toList() }, d.items.map { it.stats.keys.toList() })
        // 3153(안개의 검): 원문 순서 공격력 → 공격 속도 → 생명력 흡수
        assertEquals(listOf("attackdamage", "attackspeed", "lifesteal"), d.itemsById["3153"]!!.stats.keys.toList())
        assertEquals("3095", d.itemsById["3097"]?.id) // 바뀐 id — 옛 빌드도 읽힌다
    }

    @Test fun localesShareIdsAndOrder() {
        assertEquals(ko.augments.map { it.id }, en.augments.map { it.id })
        assertEquals(ko.champions.map { it.id }, en.champions.map { it.id })
        assertEquals(ko.items.map { it.id }, en.items.map { it.id })
    }

    @Test fun optionalAugmentFields() {
        assertTrue(ko.augments.none { it.transmuted }) // 데이터에는 없다
        assertTrue(ko.augments.count { it.augmentNameId.isNullOrEmpty() } <= 1)
    }

    @Test fun tierRowsJoinChampionsByKey() {
        assertTrue(ko.tierlist.aram.all { ko.championsByKey[it.key] != null })
        val rawFirst = RepoData.raw("tierlist.json").jsonObject["aram"]!!.jsonArray[0].jsonObject["augments"]!!.jsonArray
            .map { e -> e.jsonArray.map { it.jsonPrimitive.int } }
        assertEquals(rawFirst, ko.tierlist.aram[0].augments.map { listOf(it.index, it.winRate, it.sourceTier) })
    }

    @Test fun transmutedDisplayName() {
        val aug = ko.augments[0]
        assertEquals(aug.name, ko.displayName(aug))
        assertEquals("전환: ${aug.name}", ko.displayName(aug.copy(transmuted = true)))
        assertEquals("Transmute: ${aug.name}", en.displayName(aug.copy(transmuted = true)))
    }

    @Test fun resolveIdsDropsUnknown() {
        val a = ko.augments
        assertEquals(listOf(a[0].id, a[1].id), resolveIds(listOf(a[0].id, "no-such-augment", a[1].id), ko.augmentsById).map { it.id })
        assertTrue(resolveIds(null, ko.augmentsById).isEmpty())
    }

    @Test fun storeSwitchesLocaleAndKeepsDataOnFailure() {
        val store = GameDataStore(AppLocale.ko, RepoData::gameData)
        store.setLocale(AppLocale.en)
        assertEquals(AppLocale.en, store.data.value.locale)

        val failing = GameDataStore(AppLocale.ko) { l -> if (l == AppLocale.en) error("x") else RepoData.gameData(l) }
        failing.setLocale(AppLocale.en)
        assertEquals(AppLocale.ko, failing.data.value.locale)
    }

    @Test fun championTagsAndLabels() {
        assertEquals(listOf("Fighter", "Assassin", "Mage", "Tank", "Marksman", "Support"), CHAMPION_TAGS)
        assertEquals("원거리", championTagLabel("Marksman", AppLocale.ko))
        assertEquals("Marksman", championTagLabel("Marksman", AppLocale.en))
    }

    @Test fun versionFeedsCdn() {
        assertEquals(ko.version.ddragonVersion, ko.cdn.ddragonVersion)
        assertNotNull(ko.headlinerTexts.skills["q"])
        assertFalse(ko.tierlist.augIds.isEmpty())
    }
}
