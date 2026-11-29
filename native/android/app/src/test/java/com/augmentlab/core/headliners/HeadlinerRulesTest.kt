package com.augmentlab.core.headliners

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.RepoData
import com.augmentlab.core.headliners.HeadlinerRules as R
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// RN `scripts/check-headliners.ts` 항목을 옮겼다. 통계는 20만 회, 허용 오차 ±1%. 난수는 시드 고정.
class HeadlinerRulesTest {
    private val rolls = 200_000
    private fun near(actual: Int, expected: Double, what: String) =
        assertTrue("$what: ${actual.toDouble() / rolls} vs $expected", abs(actual.toDouble() / rolls - expected) <= 0.01)

    @Test fun ids() {
        assertEquals(listOf("kda", "pentakill", "heartsteel", "true-damage", "disco", "cafe-cuties", "bees", "command-line", "worlds", "arcade", "debonair", "la-ilusion", "maestro"), HeadlinerId.entries.map { it.id })
        assertEquals(listOf("aphelios", "ezreal", "kayn", "ksante", "sett", "yone"), StickerId.entries.map { it.id })
        assertEquals(listOf("kda", "pentakill", "heartsteel", "command-line", "worlds", "maestro"), R.draftEventIds.map { it.id })
        assertEquals(HeadlinerId.TrueDamage, HeadlinerId.of("true-damage"))
        assertNull(HeadlinerId.of("nope"))
    }

    @Test fun pureRules() {
        assertEquals(listOf(SkillKey.Q, SkillKey.W, SkillKey.E), R.skillChoices(emptyList()))
        assertEquals(listOf(SkillKey.W, SkillKey.E, SkillKey.R), R.skillChoices(listOf(SkillKey.Q)))
        assertEquals(listOf(SkillKey.Q, SkillKey.E, SkillKey.R), R.skillChoices(listOf(SkillKey.W)))
        assertEquals(listOf(SkillKey.Q, SkillKey.W, SkillKey.R), R.skillChoices(listOf(SkillKey.E)))
        assertEquals(Rarity.Gold, R.nextRarity(Rarity.Silver))
        assertEquals(Rarity.Prismatic, R.nextRarity(Rarity.Gold))
        assertNull(R.nextRarity(Rarity.Prismatic))
        for (id in HeadlinerId.entries.map { it.id }) {
            assertEquals(id, if (id in listOf("kda", "worlds")) 5 else 4, R.roundsFor(id))
            assertEquals(id, if (id == "maestro") 4 else 3, R.cardsFor(id))
        }
        assertEquals(3, R.cardsFor("unknown"))
        assertEquals(4, R.roundsFor("unknown"))
        assertEquals(0, R.anvilCount(emptyList()))
        assertEquals(0, R.anvilCount(listOf("yone", "sett")))
        assertEquals(2, R.anvilCount(listOf("aphelios")))
        assertEquals(4, R.anvilCount(listOf("aphelios", "yone", "aphelios", "unknown")))
    }

    @Test fun textsCoverEveryId() {
        for (locale in AppLocale.entries) {
            val t = RepoData.gameData(locale).headlinerTexts
            assertEquals("$locale", HeadlinerId.entries.map { it.id }.toSet(), t.headliners.keys)
            assertEquals("$locale", StickerId.entries.map { it.id }.toSet(), t.stickers.keys)
            assertEquals("$locale", SkillKey.entries.map { it.id }.toSet(), t.skills.keys)
            assertTrue("$locale", "{spell}" in t.skillTitle && "{n}" in t.anvils)
        }
    }

    @Test fun headlinerRollIsUniform() {
        val rng = Random(1)
        val counts = (0 until rolls).groupingBy { R.rollHeadliner(rng) }.eachCount()
        assertEquals(HeadlinerId.entries.size, counts.size)
        counts.forEach { (id, n) -> near(n, 1.0 / HeadlinerId.entries.size, id.id) }
    }

    @Test fun roundStickers() {
        val rng = Random(2)
        val emptySlots = IntArray(3)
        val seen = mutableSetOf<StickerId>()
        repeat(rolls) {
            val slots = R.rollRoundStickers(rng)
            val members = slots.filterNotNull()
            assertTrue(slots.size == 3 && members.size == 2 && members.toSet().size == 2)
            emptySlots[slots.indexOf(null)]++
            seen += members
        }
        emptySlots.forEachIndexed { i, n -> near(n, 1.0 / 3, "빈칸 $i") }
        assertEquals(StickerId.entries.size, seen.size)
    }

    @Test fun rerollSticker() {
        val rng = Random(3)
        var filled = 0
        repeat(rolls) {
            val before = R.rollRoundStickers(rng)
            val empty = before.indexOf(null)
            val kept = (empty + 1) % 3
            assertEquals(before, R.rerollSlotSticker(before, kept, rng)) // 붙은 멤버는 그대로
            val after = R.rerollSlotSticker(before, empty, rng)
            for (j in 0 until 3) if (j != empty) assertEquals(before[j], after[j])
            after[empty]?.let {
                filled++
                assertFalse(it in before) // 같은 멤버가 두 번 붙지 않는다
            }
        }
        near(filled, 0.5, "리롤로 붙음")
    }
}
