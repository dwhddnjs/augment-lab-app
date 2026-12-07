// RN scripts/check-headliners.ts·iOS HeadlinerRulesTests·Android HeadlinerRulesTest를 옮겼다. 통계는 20만 회 ±1%, 시드 고정.
import { describe, expect, it } from 'vitest'
import { loadGameData } from '../data/load.ts'
import { LOCALES } from '../data/locale.ts'
import type { SkillKey } from '../data/models.ts'
import {
  anvilCount,
  ARAM_ROUNDS,
  cardsFor,
  DRAFT_EVENT_IDS,
  HEADLINER_IDS,
  isHeadlinerId,
  nextRarity,
  rerollSlotSticker,
  rollHeadliner,
  rollRoundStickers,
  roundsFor,
  seededRandom,
  skillChoices,
  STICKER_IDS,
  type StickerId,
} from './rules.ts'

const ROLLS = 200_000
const near = (count: number, expected: number) => expect(Math.abs(count / ROLLS - expected)).toBeLessThanOrEqual(0.01)

describe('헤드라이너 규칙', () => {
  it('ID 목록', () => {
    expect(HEADLINER_IDS).toEqual(['kda', 'pentakill', 'heartsteel', 'true-damage', 'disco', 'cafe-cuties', 'bees', 'command-line', 'worlds', 'arcade', 'debonair', 'la-ilusion', 'maestro'])
    expect(STICKER_IDS).toEqual(['aphelios', 'ezreal', 'kayn', 'ksante', 'sett', 'yone'])
    expect(DRAFT_EVENT_IDS).toEqual(['kda', 'pentakill', 'heartsteel', 'command-line', 'worlds', 'maestro'])
    expect(isHeadlinerId('true-damage')).toBe(true)
    expect(isHeadlinerId('nope')).toBe(false)
    expect(isHeadlinerId(3)).toBe(false)
  })

  it('순수 규칙', () => {
    expect(skillChoices([])).toEqual(['q', 'w', 'e'])
    expect(skillChoices(['q'])).toEqual(['w', 'e', 'r'])
    expect(skillChoices(['w'])).toEqual(['q', 'e', 'r'])
    expect(skillChoices(['e'])).toEqual(['q', 'w', 'r'])
    expect(nextRarity('silver')).toBe('gold')
    expect(nextRarity('gold')).toBe('prismatic')
    expect(nextRarity('prismatic')).toBeNull()
    for (const id of HEADLINER_IDS) {
      expect(roundsFor(id)).toBe(id === 'kda' || id === 'worlds' ? 5 : 4)
      expect(cardsFor(id)).toBe(id === 'maestro' ? 4 : 3)
    }
    expect(cardsFor('unknown')).toBe(3)
    expect(roundsFor('unknown')).toBe(ARAM_ROUNDS)
    expect(anvilCount([])).toBe(0)
    expect(anvilCount(['yone', 'sett'])).toBe(0)
    expect(anvilCount(['aphelios'])).toBe(2)
    expect(anvilCount(['aphelios', 'yone', 'aphelios', 'unknown'])).toBe(4)
  })

  it.each(LOCALES)('%s: 텍스트가 모든 ID·스티커·스킬을 덮고 치환자가 있다', async (locale) => {
    const t = (await loadGameData(locale)).headliners
    expect(Object.keys(t.headliners).sort()).toEqual([...HEADLINER_IDS].sort())
    expect(Object.keys(t.stickers).sort()).toEqual([...STICKER_IDS].sort())
    expect(Object.keys(t.skills).sort()).toEqual(['e', 'q', 'r', 'w'])
    expect(t.skillTitle).toContain('{spell}')
    expect(t.anvils).toContain('{n}')
  })

  it('seededRandom은 SplitMix64 수열(시드 0 첫 값 0xe220a8397b1dcdaf)', () => {
    expect(seededRandom(0)()).toBe(Number(0xe220a8397b1dcdafn >> 11n) / 2 ** 53)
    const a = seededRandom(7)
    const b = seededRandom(7n)
    for (let i = 0; i < 100; i++) {
      const x = a()
      expect(x).toBe(b())
      expect(x >= 0 && x < 1).toBe(true)
    }
  })
})

describe('통계 (20만 회 ±1%)', () => {
  it('헤드라이너 무작위는 균등', () => {
    const random = seededRandom(1)
    const counts = new Map<string, number>()
    for (let i = 0; i < ROLLS; i++) {
      const id = rollHeadliner(random)
      counts.set(id, (counts.get(id) ?? 0) + 1)
    }
    expect(counts.size).toBe(HEADLINER_IDS.length)
    for (const n of counts.values()) near(n, 1 / HEADLINER_IDS.length)
  })

  it('라운드 스티커: 서로 다른 멤버 2명 + 빈칸 1개, 빈칸 위치 균등', () => {
    const random = seededRandom(2)
    const emptySlots = [0, 0, 0]
    const seen = new Set<StickerId>()
    for (let i = 0; i < ROLLS; i++) {
      const slots = rollRoundStickers(random)
      const members = slots.filter((s): s is StickerId => s !== null)
      expect(slots.length === 3 && members.length === 2 && new Set(members).size === 2).toBe(true)
      emptySlots[slots.indexOf(null)]!++
      for (const m of members) seen.add(m)
    }
    for (const n of emptySlots) near(n, 1 / 3)
    expect(seen.size).toBe(STICKER_IDS.length)
  })

  it('리롤: 붙은 멤버는 그대로, 빈칸은 50%로 아직 없는 멤버', () => {
    const random = seededRandom(3)
    let filled = 0
    for (let i = 0; i < ROLLS; i++) {
      const before = rollRoundStickers(random)
      const empty = before.indexOf(null)
      expect(rerollSlotSticker(before, (empty + 1) % 3, random)).toEqual(before)
      const after = rerollSlotSticker(before, empty, random)
      for (let j = 0; j < 3; j++) if (j !== empty) expect(after[j]).toBe(before[j])
      const got = after[empty]
      if (got) {
        filled++
        expect(before.includes(got)).toBe(false)
      }
    }
    near(filled, 0.5)
  })
})

/**
 * 골든 — 13종 × 50판(시드 0..49, iOS AramTests.simulateFullDraft와 같은 시드·짝수 시드 리롤).
 * 엔진(W-24) 없이 규칙만으로 한 판의 흐름을 끝까지 굴린다: 라운드 수·카드 수·스티커·펜타킬 스킬 두 번.
 */
describe('골든: 13종 × 50판', () => {
  it.each(HEADLINER_IDS)('%s', (headliner) => {
    for (let seed = 0; seed < 50; seed++) {
      const random = seededRandom(seed)
      const skills: SkillKey[] = []
      const stickers: StickerId[] = []
      let rounds = 0
      if (headliner === 'pentakill') skills.push(skillChoices(skills)[0]!)
      while (rounds < roundsFor(headliner)) {
        const cards = cardsFor(headliner)
        expect(cards).toBe(headliner === 'maestro' ? 4 : 3)
        let slots: (StickerId | null)[] = headliner === 'heartsteel' ? rollRoundStickers(random) : [null, null, null]
        expect(slots.filter(Boolean).length).toBe(headliner === 'heartsteel' ? 2 : 0)
        if (seed % 2 === 0 && headliner === 'heartsteel') {
          const before = slots
          slots = rerollSlotSticker(slots, 0, random)
          if (before[0]) expect(slots).toEqual(before)
        }
        const sticker = slots[1]
        if (sticker) stickers.push(sticker)
        rounds++
      }
      if (headliner === 'pentakill') {
        const second = skillChoices(skills)
        expect(second).toContain('r')
        expect(second).not.toContain(skills[0])
        skills.push(second[0]!)
      }
      expect(rounds).toBe(headliner === 'kda' || headliner === 'worlds' ? 5 : 4)
      expect(skills.length).toBe(headliner === 'pentakill' ? 2 : 0)
      expect(new Set(skills).size).toBe(skills.length)
      if (headliner !== 'heartsteel') expect(stickers).toEqual([])
      expect(anvilCount(stickers)).toBe(stickers.filter((s) => s === 'aphelios').length * 2)
    }
  })
})
