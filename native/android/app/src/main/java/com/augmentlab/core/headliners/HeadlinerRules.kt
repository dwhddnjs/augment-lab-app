package com.augmentlab.core.headliners

import com.augmentlab.core.data.Rarity
import kotlin.random.Random
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// 헤드라이너 규칙 (RN `src/features/headliners/rules.ts`). spec/aram.md §2.1.
// 난수는 `rng`로 주입한다 — 앱은 `Random.Default`, 테스트는 시드 고정 `Random(seed)`.

/** `id` = RN·저장 형식의 문자열 */
@Serializable
enum class HeadlinerId(val id: String) {
    @SerialName("kda") Kda("kda"),
    @SerialName("pentakill") Pentakill("pentakill"),
    @SerialName("heartsteel") Heartsteel("heartsteel"),
    @SerialName("true-damage") TrueDamage("true-damage"),
    @SerialName("disco") Disco("disco"),
    @SerialName("cafe-cuties") CafeCuties("cafe-cuties"),
    @SerialName("bees") Bees("bees"),
    @SerialName("command-line") CommandLine("command-line"),
    @SerialName("worlds") Worlds("worlds"),
    @SerialName("arcade") Arcade("arcade"),
    @SerialName("debonair") Debonair("debonair"),
    @SerialName("la-ilusion") LaIlusion("la-ilusion"),
    @SerialName("maestro") Maestro("maestro");

    companion object {
        /** 모르는 값이면 null (RN `isHeadlinerId`) */
        fun of(id: String?) = entries.firstOrNull { it.id == id }
    }
}

@Serializable
enum class StickerId(val id: String) {
    @SerialName("aphelios") Aphelios("aphelios"),
    @SerialName("ezreal") Ezreal("ezreal"),
    @SerialName("kayn") Kayn("kayn"),
    @SerialName("ksante") Ksante("ksante"),
    @SerialName("sett") Sett("sett"),
    @SerialName("yone") Yone("yone");

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id }
    }
}

@Serializable
enum class SkillKey(val id: String) {
    @SerialName("q") Q("q"),
    @SerialName("w") W("w"),
    @SerialName("e") E("e"),
    @SerialName("r") R("r");

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id }
    }
}

object HeadlinerRules {
    const val ARAM_ROUNDS = 4

    /** 드래프트 규칙을 바꾸는 헤드라이너 — 홈 StartCard에서 앞에 놓는다 */
    val draftEventIds = listOf(HeadlinerId.Kda, HeadlinerId.Pentakill, HeadlinerId.Heartsteel, HeadlinerId.CommandLine, HeadlinerId.Worlds, HeadlinerId.Maestro)
    private val bonusRoundIds = setOf("kda", "worlds")
    private const val ANVILS_PER_APHELIOS = 2

    /** ponytail: 공개값이 없다 — RN과 같이 플레이 경험으로 정한 50%. 실측이 생기면 바꾼다. */
    private const val REROLL_STICKER_CHANCE = 0.5

    fun rollHeadliner(rng: Random = Random.Default): HeadlinerId = HeadlinerId.entries.random(rng)

    /** maestro 4장, 나머지 3장(모르는 id 포함) */
    fun cardsFor(id: String) = if (id == "maestro") 4 else 3

    /** kda·worlds는 보너스 픽으로 5라운드 */
    fun roundsFor(id: String) = if (id in bonusRoundIds) ARAM_ROUNDS + 1 else ARAM_ROUNDS

    fun nextRarity(rarity: Rarity): Rarity? = when (rarity) {
        Rarity.Silver -> Rarity.Gold
        Rarity.Gold -> Rarity.Prismatic
        Rarity.Prismatic -> null
    }

    /** 펜타킬: 첫 선택은 Q/W/E, 두 번째는 남은 키(R 포함) */
    fun skillChoices(chosen: List<SkillKey>): List<SkillKey> =
        if (chosen.isEmpty()) listOf(SkillKey.Q, SkillKey.W, SkillKey.E) else SkillKey.entries.filterNot { it in chosen }

    /** HEARTSTEEL: 3칸 중 2칸에 서로 다른 멤버, 1칸은 빈칸. 난수 순서는 RN과 같다(빈칸 위치 → 멤버). */
    fun rollRoundStickers(rng: Random = Random.Default): List<StickerId?> {
        val members = StickerId.entries.toMutableList()
        val empty = rng.nextInt(3)
        return (0 until 3).map { i -> if (i == empty) null else members.removeAt(rng.nextInt(members.size)) }
    }

    /** 리롤: 붙어 있던 멤버는 그 칸에 남는다. 빈칸은 50% 확률로 아직 안 붙은 멤버를 받는다. */
    fun rerollSlotSticker(stickers: List<StickerId?>, idx: Int, rng: Random = Random.Default): List<StickerId?> {
        if (stickers[idx] != null || rng.nextDouble() >= REROLL_STICKER_CHANCE) return stickers
        val free = StickerId.entries.filterNot { it in stickers }
        return stickers.toMutableList().also { it[idx] = free.random(rng) }
    }

    /** 저장된 스티커(모르는 값 포함) 중 aphelios 1개당 모루 2개 */
    fun anvilCount(stickers: List<String>) = stickers.count { it == StickerId.Aphelios.id } * ANVILS_PER_APHELIOS
}
