package com.augmentlab.core.tierlist

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.RepoData
import com.augmentlab.core.data.Tier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// pct 기대값은 node `(n*100).toFixed(1)`로 뽑았다(2026-12-01). 섹션·그룹은 원본 데이터에서 따로 다시 계산해 비교한다.
// 아래 `checkTierlist*`는 RN `scripts/check-tierlist.ts`의 assert를 그대로 옮겼다.
class TierlistTest {
    private val ko = RepoData.gameData(AppLocale.ko)
    private val en = RepoData.gameData(AppLocale.en)
    private val file = ko.tierlist
    private val rows = file.aram

    @Test fun pctMatchesJsToFixed() = listOf(
        0.583 to "58.3%", 0.1164 to "11.6%", 0.1225 to "12.3%", 0.0725 to "7.2%", 0.0005 to "0.1%",
        0.99999 to "100.0%", 0.0 to "0.0%", 1.0 to "100.0%", 0.5555 to "55.5%", 0.12345 to "12.3%",
        0.814 to "81.4%", 0.125 to "12.5%", 0.00049 to "0.0%",
    ).forEach { (n, s) -> assertEquals("$n", s, Tierlist.pct(n)) }

    @Test fun augTierMapping() =
        assertEquals(listOf(Tier.D, Tier.S, Tier.A, Tier.B, Tier.C, Tier.D), (0..5).map(Tierlist::augTier))

    @Test fun formatSourceFillsOnce() {
        assertEquals("${file.patch} · ${file.date} · {patch}", Tierlist.formatSource("{patch} · {date} · {patch}", file))
        assertEquals(rows[3], Tierlist.findRow(rows, rows[3].key))
        assertNull(Tierlist.findRow(rows, "nope"))
    }

    // ─── check-tierlist.ts: 생성물 ───

    @Test fun checkTierlistMetaAndItems() {
        assertTrue(file.patch.isNotEmpty() && file.date.isNotEmpty())
        assertFalse(Tierlist.formatSource("{patch} {date}", file).contains("{"))
        assertEquals(ko.tierItemsById.keys.toList(), en.tierItemsById.keys.toList()) // ko/en id·순서
        assertTrue((ko.tierItemsById.values + en.tierItemsById.values).all { it.name.isNotEmpty() })
        assertTrue("챔피언 ${rows.size}명", rows.size >= 150)
        val referenced = rows.flatMap { it.build + it.situational }.toSet()
        assertEquals(ko.tierItemsById.keys.sorted(), referenced.sorted()) // 사전 = 실제 참조
    }

    @Test fun checkTierlistRows() {
        val pool = ko.augmentPool.associate { it.id to it.rarity }
        val seen = mutableSetOf<String>()
        rows.forEachIndexed { i, row ->
            val k = row.key
            assertTrue("앱에 없는 챔피언 key $k", ko.championsByKey.containsKey(k))
            assertTrue("챔피언 중복 $k", seen.add(k))
            assertTrue("$k 승률 ${row.score}", row.score in 0.2..0.8)
            assertTrue("$k 픽률 ${row.sub}", row.sub in 0.0..1.0)
            if (i > 0) assertTrue("정렬이 깨졌다 ($i $k)", row.tier >= rows[i - 1].tier)

            val rarities = mutableSetOf<Rarity>()
            row.augments.forEachIndexed { j, e ->
                val slug = file.augIds[e.index]
                assertTrue("$k: 증강 데이터에 없는 id $slug", ko.augmentsById.containsKey(slug))
                val rarity = pool[slug] ?: return@forEachIndexed // 풀 밖 — 화면이 빼고 그린다
                assertTrue("$k: $slug 승률 ${e.winRate}", e.winRate in 2000..8000)
                assertTrue("$k: $slug 티어 ${e.sourceTier}", e.sourceTier in 1..4)
                assertEquals(Tier.entries[e.sourceTier - 1], Tierlist.augTier(e.sourceTier))
                if (j > 0) assertTrue("$k: 증강 승률 정렬", e.winRate <= row.augments[j - 1].winRate)
                rarities += rarity
            }
            assertEquals("$k: 희귀도 $rarities", 3, rarities.size)

            assertTrue("$k: 빌드 ${row.build.size}개", row.build.size <= 6)
            assertEquals("$k: 빌드 중복", row.build.size, row.build.toSet().size)
            assertEquals("$k: 상황템 중복", row.situational.size, row.situational.toSet().size)
            (row.build + row.situational).forEach { assertTrue("$k: 사전에 없는 아이템 $it", ko.tierItemsById.containsKey(it)) }
            row.situational.forEach { assertFalse("$k: 상황템 $it 가 빌드와 겹친다", it in row.build) }

            assertTrue("$k: 스펠 ${row.spells}", row.spells.size == 0 || row.spells.size == 2)
            row.spells.forEach { assertTrue("$k: 스펠 $it 아이콘 없음", file.spellIcons.containsKey("$it")) }
            assertTrue("$k: 스펠 픽률 ${row.spellPick}", row.spellPick in 0.0..1.0)
        }
    }

    @Test fun checkTierlistSections() {
        val sections = Tierlist.sections(rows)
        assertEquals(Tier.entries.toList(), sections.map { it.tier })
        assertEquals(rows, sections.flatMap { s -> s.rows.flatten() }) // 빠짐없이, 순서 그대로
        sections.forEach { s ->
            assertTrue(s.rows.all { it.size <= Tierlist.COLUMNS })
            assertTrue(s.rows.flatten().all { it.tier == s.tier })
        }
        val target = rows.last()
        val filtered = Tierlist.sections(rows) { it.key == target.key }
        assertEquals(listOf(Tierlist.Section(target.tier, listOf(listOf(target)))), filtered)
        assertTrue(Tierlist.sections(rows) { false }.isEmpty())
    }

    // ─── use-augment-groups.ts ───

    @Test fun augmentGroupsMatchRawJoin() {
        val pool = ko.augmentPool.map { it.id }.toSet()
        rows.take(10).forEach { row ->
            val groups = Tierlist.augmentGroups(row, ko)
            assertEquals(listOf(Rarity.Prismatic, Rarity.Gold, Rarity.Silver).filter { r -> groups.any { it.rarity == r } }, groups.map { it.rarity })
            groups.forEach { g ->
                // 원본에서 다시 계산: 풀에 있는 증강만, 희귀도별로 소스 티어 오름차순(동률은 원래 순서)
                val expected = row.augments.withIndex()
                    .filter { (_, e) -> file.augIds[e.index].let { it in pool && ko.augmentsById[it]?.rarity == g.rarity } }
                    .sortedWith(compareBy({ it.value.sourceTier }, { it.index }))
                    .map { file.augIds[it.value.index] }
                assertEquals(expected, g.list.map { it.augment.id })
            }
        }
        assertTrue(Tierlist.augmentGroups(null, ko).isEmpty())
    }
}
