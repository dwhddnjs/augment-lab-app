package com.augmentlab.core.aram

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.RepoData
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.HeadlinerRules
import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.core.headliners.StickerId
import com.augmentlab.core.storage.BuildHeadliner
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** RN `check-rarity-odds.mjs` + `check-transmute.ts` 항목, 그리고 헤드라이너별 한 판 시뮬레이션. */
class AramTest {
    private val all = RepoData.gameData(AppLocale.ko).augmentPool
    private val transmutes = setOf("transmute-gold", "transmute-prismatic", "transmute-chaos", AramRules.PANDORA_ID)
    private val normal = all.filter { it.id !in transmutes }
    private fun byId(id: String) = all.firstOrNull { it.id == id } ?: error("칼바람 풀에 $id 가 없다")

    // ─── check-rarity-odds.mjs (20만 회, ±3%p) ───

    @Test fun rarityOdds() {
        val rng = Random(1)
        val rolls = 200_000
        assertTrue(abs(AramRules.rarityOdds.sumOf { it.second } - 1) < 1e-9)
        val counts = (0 until rolls).groupingBy { AramRules.rollRarity(rng = rng) }.eachCount()
        AramRules.rarityOdds.forEach { (rarity, expected) ->
            assertTrue("$rarity", abs((counts[rarity] ?: 0).toDouble() / rolls - expected) <= 0.03)
        }

        var silver = 0
        repeat(rolls) {
            val r = AramRules.rollRarity(AramRules.commandLineOdds, rng)
            assertNotEquals("커맨드 라인 라운드에 프리즘", Rarity.Prismatic, r)
            if (r == Rarity.Silver) silver++
        }
        assertTrue(abs(silver.toDouble() / rolls - 0.5) <= 0.03)
    }

    // ─── check-transmute.ts ───

    @Test fun cardPoolRules() {
        val n = normal
        assertFalse("1라운드에 판도라", AramRules.cardPool(all, emptyList(), emptyList()).any { it.id == AramRules.PANDORA_ID })
        assertTrue("2라운드부터 판도라", AramRules.cardPool(all, emptyList(), listOf(n[0])).any { it.id == AramRules.PANDORA_ID })
        assertFalse("exclude가 빠지지 않는다", AramRules.cardPool(all, listOf(n[0].id), listOf(n[0])).any { it.id == n[0].id })

        val r = AramRules.applyPick(n[1], listOf(n[0]), all, setOf(n[0].id, n[1].id), Random(2))
        assertEquals(listOf(n[0].id, n[1].id), r.picked.map { it.id })
        assertTrue(r.granted.isEmpty())
    }

    @Test fun transmuteAndPandora() {
        val rng = Random(3)
        val n = normal
        repeat(2_000) { i ->
            val had = listOf(n[i % n.size], n[(i + 7) % n.size], n[(i + 13) % n.size])
            val exclude = had.map { it.id }.toSet()

            for ((id, count, rarity) in listOf(Triple("transmute-gold", 1, Rarity.Gold), Triple("transmute-prismatic", 1, Rarity.Prismatic), Triple("transmute-chaos", 2, null))) {
                val r = AramRules.applyPick(byId(id), had, all, exclude + id, rng)
                assertEquals("$id 개수", had.size + count, r.picked.size)
                assertEquals("$id 가 기존 증강을 건드렸다", had, r.picked.take(had.size))
                r.granted.forEach { g ->
                    assertFalse("$id 가 이미 얻은 증강을 다시 줬다", g.id in exclude)
                    assertFalse("$id 가 전환 증강을 줬다(연쇄)", g.id in transmutes)
                    if (rarity != null) assertEquals("$id 등급", rarity, g.rarity)
                }
                assertEquals("$id 가 같은 증강을 두 번 줬다", count, r.granted.map { it.id }.toSet().size)
                assertTrue("$id 로 얻은 증강에 transmuted가 없다", r.picked.drop(had.size).all { it.transmuted })
                assertTrue("원본 증강 객체가 바뀌었다", had.none { it.transmuted })
            }

            for (k in listOf(1, 3)) {
                val r = AramRules.applyPick(byId(AramRules.PANDORA_ID), had.take(k), all, exclude + AramRules.PANDORA_ID, rng)
                assertEquals("판도라 $k 개수", k, r.picked.size)
                assertTrue("판도라 결과는 전환된 프리즘", r.picked.all { it.rarity == Rarity.Prismatic && it.transmuted && it.id !in exclude })
                assertEquals("판도라가 같은 증강을 두 번 줬다", k, r.picked.map { it.id }.toSet().size)
            }
        }
    }

    // ─── 상태 머신 ───

    /** 헤드라이너마다 50판을 끝까지 굴린다(짝수 시드는 리롤 섞어서). */
    @Test fun simulateFullDraft() = HeadlinerId.entries.forEach { h ->
        repeat(50) { seed ->
            val d = AramDraft(all, h, Random(seed))
            var result: AramPickResult? = null
            var steps = 0
            while (result?.done != true) {
                assertTrue("$h 끝나지 않는다", ++steps <= 10)
                if (d.needsSkillPick) {
                    result = d.pickSkill(HeadlinerRules.skillChoices(d.progress.skills)[0])
                    continue
                }
                assertEquals(d.cardCount, d.currentCards.size)
                assertTrue("이미 얻은 증강이 카드로 나왔다", d.currentCards.none { it.id in d.taken })
                if (d.round == 0) assertTrue(d.currentCards.none { it.id == AramRules.PANDORA_ID })
                if (h == HeadlinerId.Heartsteel) assertEquals(2, d.slotStickers.count { it != null })
                else assertTrue(d.slotStickers.all { it == null })
                if (seed % 2 == 0) {
                    d.reroll(0)
                    assertNull("슬롯 리롤은 라운드당 1회", d.reroll(0))
                }
                val stickers = d.progress.stickers.size
                val sticker = d.slotStickers[1]
                result = d.pick(1)
                assertEquals(stickers + (if (sticker == null) 0 else 1), d.progress.stickers.size)
            }
            val r = result!!
            assertEquals(d.rounds, d.round)
            assertEquals("같은 증강 두 번", r.picked.size, r.picked.map { it.id }.toSet().size)
            assertTrue("전환 카드가 빌드에 들어갔다", r.picked.none { it.id in transmutes })
            assertEquals(if (h == HeadlinerId.Pentakill) 2 else 0, r.progress.skills.size)
            if (h == HeadlinerId.Pentakill) assertTrue("마지막 스킬은 상태에 넣지 않는다", d.needsSkillPick)
        }
    }

    @Test fun roundsAndCards() {
        assertEquals(5, AramDraft(all, HeadlinerId.Kda).rounds)
        assertEquals(5, AramDraft(all, HeadlinerId.Worlds).rounds)
        assertEquals(4, AramDraft(all, HeadlinerId.Maestro).currentCards.size)
        assertEquals(4, AramDraft(all, HeadlinerId.Disco).rounds)
    }

    @Test fun rerollKeepsRarityAndSticker() = repeat(200) { seed ->
        val d = AramDraft(all, HeadlinerId.Heartsteel, Random(seed))
        val before = d.currentCards[0]
        val sticker = d.slotStickers[0]
        val after = d.reroll(0) ?: return@repeat
        assertTrue(after.id != before.id && after.rarity == before.rarity)
        if (sticker != null) assertEquals("붙은 스티커는 그대로", sticker, d.slotStickers[0])
        val placed = d.slotStickers.filterNotNull()
        assertEquals(placed.size, placed.toSet().size)
    }

    @Test fun commandLineHack() = repeat(200) { seed ->
        val d = AramDraft(all, HeadlinerId.CommandLine, Random(seed))
        assertTrue("커맨드 라인은 실버·골드로 시작", d.currentCards.none { it.rarity == Rarity.Prismatic })
        assertTrue(d.hacked)
        val rarity = d.currentCards[0].rarity
        assertEquals("첫 리롤은 한 단계 위", HeadlinerRules.nextRarity(rarity), d.reroll(0)?.rarity)
        assertFalse(d.hacked)
        val second = d.currentCards[1].rarity
        assertEquals("두 번째 리롤은 등급 유지", second, d.reroll(1)?.rarity)
        d.pick(0)
        assertTrue("다음 라운드에 다시 해킹", d.hacked)
    }

    @Test fun progressConvertsToBuildHeadliner() = assertEquals(
        BuildHeadliner("heartsteel", listOf(SkillKey.Q), listOf("sett")),
        HeadlinerProgress(HeadlinerId.Heartsteel, listOf(SkillKey.Q), listOf(StickerId.Sett)).toBuildHeadliner(),
    )
}
