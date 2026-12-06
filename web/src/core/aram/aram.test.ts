// RN check-rarity-odds.mjs·check-transmute.ts, iOS AramTests(simulateFullDraft 포함)를 옮겼다. 시드 범위는 iOS와 같다.
import { describe, expect, it } from 'vitest'
import { loadGameData } from '../data/load.ts'
import type { Augment, AugmentRarity } from '../data/models.ts'
import { HEADLINER_IDS, nextRarity, seededRandom, skillChoices } from '../headliners/rules.ts'
import { AramDraft, type AramPickResult } from './draft.ts'
import { applyPick, cardPool, COMMAND_LINE_ODDS, PANDORA_ID, RARITY_ODDS, rollRarity, TRANSMUTE_IDS } from './rules.ts'

const all = (await loadGameData('ko')).augmentPool
const normal = all.filter((a) => !TRANSMUTE_IDS.has(a.id))
const byId = (id: string): Augment => {
  const a = all.find((x) => x.id === id)
  if (!a) throw new Error(`칼바람 풀에 ${id}가 없다`)
  return a
}

describe('희귀도 확률 (20만 회, ±3%p)', () => {
  const rolls = 200_000
  it('기본 확률표', () => {
    expect(Math.abs(RARITY_ODDS.reduce((s, [, p]) => s + p, 0) - 1)).toBeLessThan(1e-9)
    const random = seededRandom(1)
    const counts: Partial<Record<AugmentRarity, number>> = {}
    for (let i = 0; i < rolls; i++) {
      const r = rollRarity(RARITY_ODDS, random)
      counts[r] = (counts[r] ?? 0) + 1
    }
    for (const [rarity, p] of RARITY_ODDS) expect(Math.abs((counts[rarity] ?? 0) / rolls - p), rarity).toBeLessThanOrEqual(0.03)
  })
  it('커맨드 라인 — 프리즘 없음, 실버 50%', () => {
    const random = seededRandom(1)
    let silver = 0
    for (let i = 0; i < rolls; i++) {
      const r = rollRarity(COMMAND_LINE_ODDS, random)
      expect(r).not.toBe('prismatic')
      if (r === 'silver') silver++
    }
    expect(Math.abs(silver / rolls - 0.5)).toBeLessThanOrEqual(0.03)
  })
})

describe('전환', () => {
  it('카드 풀', () => {
    expect(cardPool(all, [], []).some((a) => a.id === PANDORA_ID), '1라운드에 판도라').toBe(false)
    expect(cardPool(all, [], [normal[0]!]).some((a) => a.id === PANDORA_ID), '2라운드부터 판도라').toBe(true)
    expect(cardPool(all, [normal[0]!.id], [normal[0]!]).some((a) => a.id === normal[0]!.id)).toBe(false)

    const r = applyPick(normal[1]!, [normal[0]!], all, new Set([normal[0]!.id, normal[1]!.id]), seededRandom(2))
    expect(r.picked.map((a) => a.id)).toEqual([normal[0]!.id, normal[1]!.id])
    expect(r.granted).toEqual([])
  })

  it('전환 증강·판도라 2000회', () => {
    const random = seededRandom(3)
    const n = normal
    const cases: [string, number, AugmentRarity | null][] = [
      ['transmute-gold', 1, 'gold'],
      ['transmute-prismatic', 1, 'prismatic'],
      ['transmute-chaos', 2, null],
    ]
    for (let i = 0; i < 2_000; i++) {
      const had = [n[i % n.length]!, n[(i + 7) % n.length]!, n[(i + 13) % n.length]!]
      const snapshot = structuredClone(had)
      const exclude = new Set(had.map((a) => a.id))

      for (const [id, count, rarity] of cases) {
        const r = applyPick(byId(id), had, all, new Set([...exclude, id]), random)
        expect(r.picked.length, id).toBe(had.length + count)
        expect(r.picked.slice(0, had.length), `${id}가 기존 증강을 건드렸다`).toEqual(had)
        for (const g of r.granted) {
          expect(exclude.has(g.id) || TRANSMUTE_IDS.has(g.id) || (rarity !== null && g.rarity !== rarity), `${id} → ${g.id}`).toBe(false)
          expect(g.transmuted, '원본 객체에 표시').toBeUndefined()
        }
        expect(new Set(r.granted.map((a) => a.id)).size).toBe(count)
        expect(r.picked.slice(had.length).every((a) => a.transmuted)).toBe(true)
      }
      for (const k of [1, 3]) {
        const r = applyPick(byId(PANDORA_ID), had.slice(0, k), all, new Set([...exclude, PANDORA_ID]), random)
        expect(r.picked.length).toBe(k)
        expect(r.picked.every((a) => a.rarity === 'prismatic' && a.transmuted && !exclude.has(a.id)), `판도라 ${k}개`).toBe(true)
        expect(new Set(r.picked.map((a) => a.id)).size).toBe(k)
      }
      expect(had, '원본 불변').toEqual(snapshot)
    }
  })
})

describe('상태 머신', () => {
  // iOS simulateFullDraft — 헤드라이너마다 시드 0..49로 끝까지 굴린다(짝수 시드는 0번 슬롯 리롤).
  it.each(HEADLINER_IDS)('한 판 끝까지 — %s', (headliner) => {
    for (let seed = 0; seed < 50; seed++) {
      const d = new AramDraft(all, headliner, seededRandom(seed))
      let result: AramPickResult | undefined
      let steps = 0
      while (result?.done !== true) {
        steps++
        expect(steps, `${headliner} 끝나지 않는다`).toBeLessThanOrEqual(10)
        if (d.needsSkillPick) {
          result = d.pickSkill(skillChoices(d.progress.skills)[0]!)
          continue
        }
        expect(d.currentCards.length).toBe(d.cardCount)
        expect(d.currentCards.some((a) => d.taken.has(a.id)), '이미 얻은 증강이 카드로 나왔다').toBe(false)
        if (d.round === 0) expect(d.currentCards.some((a) => a.id === PANDORA_ID)).toBe(false)
        if (headliner === 'heartsteel') expect(d.slotStickers.filter(Boolean).length).toBe(2)
        else expect(d.slotStickers.every((s) => s === null)).toBe(true)
        if (seed % 2 === 0) {
          d.reroll(0)
          expect(d.reroll(0), '슬롯 리롤은 라운드당 1회').toBeNull()
        }
        const stickers = d.progress.stickers.length
        const sticker = d.slotStickers[1]
        result = d.pick(1)
        expect(d.progress.stickers.length).toBe(stickers + (sticker ? 1 : 0))
      }
      expect(d.round).toBe(d.rounds)
      expect(new Set(result.picked.map((a) => a.id)).size, '같은 증강 두 번').toBe(result.picked.length)
      expect(result.picked.some((a) => TRANSMUTE_IDS.has(a.id)), '전환 카드가 빌드에 들어갔다').toBe(false)
      expect(result.progress.skills.length).toBe(headliner === 'pentakill' ? 2 : 0)
      if (headliner === 'pentakill') expect(d.needsSkillPick, '마지막 스킬은 상태에 넣지 않는다').toBe(true)
    }
  })

  it('같은 시드면 같은 판', () => {
    const play = (seed: number) => {
      const d = new AramDraft(all, undefined, seededRandom(seed))
      const log: string[] = [d.progress.id]
      for (let guard = 0; guard < 10; guard++) {
        if (d.needsSkillPick) {
          const r = d.pickSkill(skillChoices(d.progress.skills)[0]!)
          if (r.done) break
          continue
        }
        log.push(d.currentCards.map((a) => a.id).join(','), d.reroll(0)?.id ?? '-')
        if (d.pick(1).done) break
      }
      return log
    }
    expect(play(7)).toEqual(play(7))
    expect(play(7)).not.toEqual(play(8))
  })

  it('라운드·카드 수', () => {
    expect(new AramDraft(all, 'kda').rounds).toBe(5)
    expect(new AramDraft(all, 'worlds').rounds).toBe(5)
    expect(new AramDraft(all, 'maestro').currentCards.length).toBe(4)
    expect(new AramDraft(all, 'disco').rounds).toBe(4)
  })

  it('리롤은 희귀도·붙은 스티커를 유지한다', () => {
    for (let seed = 0; seed < 200; seed++) {
      const d = new AramDraft(all, 'heartsteel', seededRandom(seed))
      const before = d.currentCards[0]!
      const sticker = d.slotStickers[0]
      const after = d.reroll(0)
      if (!after) continue
      expect(after.id).not.toBe(before.id)
      expect(after.rarity).toBe(before.rarity)
      if (sticker) expect(d.slotStickers[0], '붙은 스티커는 그대로').toBe(sticker)
      const members = d.slotStickers.filter(Boolean)
      expect(new Set(members).size).toBe(members.length)
    }
  })

  it('커맨드 라인 해킹', () => {
    for (let seed = 0; seed < 200; seed++) {
      const d = new AramDraft(all, 'command-line', seededRandom(seed))
      expect(d.currentCards.every((a) => a.rarity !== 'prismatic'), '커맨드 라인은 실버·골드로 시작').toBe(true)
      expect(d.hacked).toBe(true)
      const rarity = d.currentCards[0]!.rarity
      expect(d.reroll(0)?.rarity, '첫 리롤은 한 단계 위').toBe(nextRarity(rarity))
      expect(d.hacked).toBe(false)
      const second = d.currentCards[1]!.rarity
      expect(d.reroll(1)?.rarity, '두 번째 리롤은 등급 유지').toBe(second)
      d.pick(0)
      expect(d.hacked, '다음 라운드에 다시 해킹').toBe(true)
    }
  })
})
