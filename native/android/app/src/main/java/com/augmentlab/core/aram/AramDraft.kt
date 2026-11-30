package com.augmentlab.core.aram

import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.HeadlinerRules
import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.core.headliners.StickerId
import com.augmentlab.core.storage.BuildHeadliner
import kotlin.random.Random

/** 이번 판 헤드라이너로 얻은 것(RN `progress: BuildHeadliner`). 저장할 때 `toBuildHeadliner()`. */
data class HeadlinerProgress(
    val id: HeadlinerId,
    val skills: List<SkillKey> = emptyList(),
    val stickers: List<StickerId> = emptyList(),
) {
    fun toBuildHeadliner() = BuildHeadliner(id.id, skills, stickers.map { it.id })
}

/** 픽 한 번의 결과. done이면 화면이 `picked`·`progress`로 아이템 선택에 넘어간다. */
data class AramPickResult(val picked: List<Augment>, val progress: HeadlinerProgress, val done: Boolean)

/**
 * 칼바람 드래프트 상태 머신 (RN `useAram`). UI 없음 — 화면(A-25b)은 이 상태만 그린다.
 * 값을 바꾸는 건 `reroll`·`pick`·`pickSkill`뿐이다. Compose 관찰은 화면 몫(호출 뒤 상태를 다시 읽는다).
 *
 * @param pool 뽑기 풀(`GameData.augmentPool`)
 * @param headliner 주지 않으면 판마다 무작위
 */
class AramDraft(val pool: List<Augment>, headliner: HeadlinerId? = null, private val rng: Random = Random.Default) {
    /** 헤드라이너로 얻은 것. 마지막 스킬 선택은 넣지 않는다(pickSkill 참고). */
    var progress = HeadlinerProgress(headliner ?: HeadlinerRules.rollHeadliner(rng)); private set
    var round = 0; private set
    var currentCards: List<Augment> = emptyList(); private set
    /** 빌드에 남는 증강 */
    var picked: List<Augment> = emptyList(); private set
    /** 이번 판에 고르거나 얻은 id 전부 — 빌드에서 빠진 것(전환 카드, 판도라로 바뀐 증강)도 다시 카드로 나오지 않게. */
    var taken: Set<String> = emptySet(); private set
    /** 슬롯마다 이번 라운드 리롤을 썼는지 */
    var rerolled: List<Boolean> = emptyList(); private set
    /** HEARTSTEEL 슬롯 스티커(그 밖의 헤드라이너는 전부 null) */
    var slotStickers: List<StickerId?> = emptyList(); private set
    private var hackUsed = false

    val rounds: Int get() = HeadlinerRules.roundsFor(progress.id.id)
    val cardCount: Int get() = HeadlinerRules.cardsFor(progress.id.id)
    private val odds get() = if (progress.id == HeadlinerId.CommandLine) AramRules.commandLineOdds else AramRules.rarityOdds

    /** 펜타킬은 1라운드 전(Q/W/E)과 마지막 라운드 뒤(남은 키)에 스킬을 고른다. */
    val needsSkillPick: Boolean
        get() = progress.id == HeadlinerId.Pentakill &&
            (progress.skills.isEmpty() || (round >= rounds && progress.skills.size == 1))

    /** 커맨드 라인: 라운드 첫 리롤이 해킹(한 등급 상승)이다. */
    val hacked: Boolean get() = progress.id == HeadlinerId.CommandLine && !hackUsed

    init { startRound() }

    /** 슬롯 카드를 바꾼다. 라운드당 슬롯마다 1회, 희귀도 유지(해킹이면 한 단계 위). 못 바꾸면 null. */
    fun reroll(idx: Int): Augment? {
        if (rerolled[idx]) return null
        // 리롤하는 카드 자신도 뺀다 — 같은 카드가 다시 나오면 기회만 쓰고 끝난다.
        val candidates = AramRules.cardPool(pool, taken + currentCards.map { it.id }, picked)
        val card = currentCards[idx]
        val rarity: Rarity = (if (hacked) HeadlinerRules.nextRarity(card.rarity) else null) ?: card.rarity
        val replacement = AramRules.drawOfRarity(candidates, rarity, 1, rng).firstOrNull() ?: return null

        currentCards = currentCards.toMutableList().also { it[idx] = replacement }
        rerolled = rerolled.toMutableList().also { it[idx] = true }
        hackUsed = true
        // 스티커는 슬롯에 붙어 있어 그대로다. 빈칸만 리롤로 멤버가 붙기도 한다.
        if (progress.id == HeadlinerId.Heartsteel) slotStickers = HeadlinerRules.rerollSlotSticker(slotStickers, idx, rng)
        return replacement
    }

    /** 슬롯 카드를 고른다. 마지막 라운드면 done(펜타킬은 스킬을 하나 더 골라야 끝난다). */
    fun pick(idx: Int): AramPickResult {
        val chosen = currentCards[idx]
        val outcome = AramRules.applyPick(chosen, picked, pool, taken + currentCards.map { it.id }, rng)
        taken = taken + chosen.id + outcome.granted.map { it.id }
        picked = outcome.picked
        slotStickers[idx]?.let { progress = progress.copy(stickers = progress.stickers + it) }
        round += 1
        if (round < rounds) startRound()
        return AramPickResult(picked, progress, done = round >= rounds && progress.id != HeadlinerId.Pentakill)
    }

    /**
     * 펜타킬 스킬. 두 번째 선택이면 done — 그 선택은 상태에 넣지 않는다(넣으면 needsSkillPick이 꺼져
     * 화면을 떠나는 사이에 카드가 다시 뜬다). 저장할 스킬은 결과의 progress에 있다.
     */
    fun pickSkill(skill: SkillKey): AramPickResult {
        val next = progress.copy(skills = progress.skills + skill)
        val done = next.skills.size >= 2
        if (!done) progress = next
        return AramPickResult(picked, next, done)
    }

    private fun startRound() {
        val rarity = AramRules.rollRarity(odds, rng)
        currentCards = AramRules.drawOfRarity(AramRules.cardPool(pool, taken, picked), rarity, cardCount, rng)
        rerolled = List(cardCount) { false }
        hackUsed = false
        slotStickers = if (progress.id == HeadlinerId.Heartsteel) HeadlinerRules.rollRoundStickers(rng) else List(cardCount) { null }
    }
}
