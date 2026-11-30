package com.augmentlab.core.aram

import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Rarity
import kotlin.random.Random

/**
 * 칼바람 희귀도·뽑기·전환 규칙 (RN `aram/rarity-odds.ts`·`aram/transmute.ts`). spec/aram.md §2.2–2.3.
 * 난수는 `rng`로 주입한다 — 앱은 `Random.Default`, 테스트는 시드 고정 `Random(seed)`.
 */
object AramRules {
    val rarityOdds: List<Pair<Rarity, Double>> = listOf(Rarity.Silver to 0.3, Rarity.Gold to 0.3, Rarity.Prismatic to 0.4)
    /** 커맨드 라인은 실버·골드만. 프리즘은 해킹 리롤로만 얻는다. */
    val commandLineOdds: List<Pair<Rarity, Double>> = listOf(Rarity.Silver to 0.5, Rarity.Gold to 0.5)

    /** 판도라의 상자 — 지금까지 얻은 증강을 같은 개수의 서로 다른 프리즘으로 모두 바꾼다. */
    const val PANDORA_ID = "pandora-s-box"

    /** 전환 증강: 고르면 자신은 빌드에 들어가지 않고 효과만 낸다. rarity null = 등급 무관. */
    private class Grant(val rarity: Rarity?, val count: Int)
    private val grants = mapOf(
        "transmute-gold" to Grant(Rarity.Gold, 1),
        "transmute-prismatic" to Grant(Rarity.Prismatic, 1),
        "transmute-chaos" to Grant(null, 2),
    )
    internal val transmuteIds: Set<String> = grants.keys + PANDORA_ID

    /** 라운드 하나의 희귀도. 그 라운드의 모든 카드가 같은 색이다. */
    fun rollRarity(table: List<Pair<Rarity, Double>> = rarityOdds, rng: Random = Random.Default): Rarity {
        var r = rng.nextDouble()
        for ((rarity, odds) in table) {
            if (r < odds) return rarity
            r -= odds
        }
        return table.last().first // 부동소수점 오차로 맨 끝에 닿을 때만
    }

    /** pool에서 서로 다른 count개. `used`에 든 id는 건너뛰고, 뽑은 id를 `used`에 넣는다. 모자라면 뽑히는 만큼만. */
    private fun sampleDistinct(pool: List<Augment>, count: Int, used: MutableSet<String>, rng: Random): List<Augment> {
        val available = pool.filterTo(mutableListOf()) { it.id !in used }
        val result = mutableListOf<Augment>()
        while (result.size < count && available.isNotEmpty()) {
            val chosen = available.removeAt(rng.nextInt(available.size))
            result += chosen
            used += chosen.id
        }
        return result
    }

    /** 한 등급에서 count개. 그 등급이 모자라면 나머지는 등급 무관으로 채운다(라운드가 비지 않게). */
    fun drawOfRarity(pool: List<Augment>, rarity: Rarity, count: Int, rng: Random = Random.Default): List<Augment> {
        val used = mutableSetOf<String>()
        val result = sampleDistinct(pool.filter { it.rarity == rarity }, count, used, rng)
        return if (result.size < count) result + sampleDistinct(pool, count - result.size, used, rng) else result
    }

    /** 카드로 뽑을 수 있는 증강. exclude를 빼고, 아직 아무것도 안 골랐으면 판도라도 뺀다(고르는 순간 빈 픽). */
    fun cardPool(all: List<Augment>, exclude: Iterable<String>, picked: List<Augment>): List<Augment> {
        val out = exclude.toMutableSet()
        if (picked.isEmpty()) out += PANDORA_ID
        return all.filter { it.id !in out }
    }

    /** `granted` = 새로 얻은 증강. 호출측이 taken에 넣어 다시 카드로 나오지 않게 한다. */
    data class PickOutcome(val picked: List<Augment>, val granted: List<Augment>)

    /**
     * 고른 카드를 빌드에 반영한다. 일반 증강은 그대로, 전환 증강은 자신 대신 얻은 증강이,
     * 판도라는 지금까지 얻은 수만큼의 프리즘이 빌드를 통째로 대신한다. 전환끼리는 서로를 주지 않는다.
     * exclude = 새로 얻을 수 없는 id(이미 얻은 것·이번 라운드 카드). 원본 리스트·객체는 건드리지 않는다.
     */
    fun applyPick(chosen: Augment, picked: List<Augment>, all: List<Augment>, exclude: Set<String>, rng: Random = Random.Default): PickOutcome {
        val isPandora = chosen.id == PANDORA_ID
        val grant = grants[chosen.id]
        if (grant == null && !isPandora) return PickOutcome(picked + chosen, emptyList())

        val pool = all.filter { it.id !in exclude && it.id !in transmuteIds }
        val granted = when {
            isPandora -> drawOfRarity(pool, Rarity.Prismatic, picked.size, rng)
            grant!!.rarity != null -> drawOfRarity(pool, grant.rarity, grant.count, rng)
            else -> sampleDistinct(pool, grant.count, mutableSetOf(), rng)
        }
        val marked = granted.map { it.copy(transmuted = true) }
        return PickOutcome(if (isPandora) marked else picked + marked, granted)
    }
}
