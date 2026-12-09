// 저장소 data/ JSON 정합성 — iOS GameDataTests·Android GameDataTest와 같은 검사 + spec data.md §8 티어리스트 불변식.
// 개수 스냅샷·설명 길이 같은 내용 검사는 scripts/check-augment-data.mjs가 지킨다.
import { describe, expect, it } from 'vitest'
import { loadGameData } from './load.ts'
import { LOCALES } from './locale.ts'

const both = async () => Promise.all([loadGameData('ko'), loadGameData('en')])
const ids = (list: { id: string }[]) => list.map((x) => x.id)

describe('data/ 정합성', () => {
  it.each(LOCALES)('%s: 모든 파일이 읽힌다', async (locale) => {
    const d = await loadGameData(locale)
    expect(d.augments.length && d.champions.length && d.items.length && d.tierlist.aram.length).toBeTruthy()
    expect(d.tierItemsById.size).toBeGreaterThan(0)
    expect(Object.keys(d.headliners.headliners)).toHaveLength(13)
    expect(Object.keys(d.headliners.skills).sort()).toEqual(['e', 'q', 'r', 'w'])
  })

  it('ko·en이 같은 ID·순서', async () => {
    const [ko, en] = await both()
    expect(ids(ko.augments)).toEqual(ids(en.augments))
    expect(ko.augments.map((a) => [a.rarity, a.iconPath, a.modes.join()])).toEqual(
      en.augments.map((a) => [a.rarity, a.iconPath, a.modes.join()]),
    )
    expect(ids(ko.champions)).toEqual(ids(en.champions))
    expect(ids(ko.items)).toEqual(ids(en.items))
    expect(ids(ko.tierlistItems)).toEqual(ids(en.tierlistItems))
    expect(Object.keys(ko.headliners.stickers)).toEqual(Object.keys(en.headliners.stickers))
  })

  it('증강 선택 필드: transmuted 없음, augmentNameId 빈 값 최대 1개, 희귀도 3종', async () => {
    const [ko] = await both()
    expect(ko.augments.every((a) => a.transmuted === undefined)).toBe(true)
    expect(ko.augments.filter((a) => !a.augmentNameId).length).toBeLessThanOrEqual(1)
    expect(new Set(ko.augments.map((a) => a.rarity))).toEqual(new Set(['silver', 'gold', 'prismatic']))
    expect(ko.augmentsById.size).toBe(ko.augments.length) // id 중복 없음
  })

  it('aram-item-ids는 전부 items에 있다', async () => {
    const [ko] = await both()
    expect(ko.aramItemIds.every((id) => ko.itemsById.has(id))).toBe(true)
    expect(ko.itemsById.get('3097')?.id).toBe('3095') // 바뀐 id — 옛 빌드도 읽힌다
  })

  it('티어리스트 행: 챔피언 key 유효·유일, 티어순, 수치 범위', async () => {
    const [ko] = await both()
    const rows = ko.tierlist.aram
    expect(ko.tierlist.patch && ko.tierlist.date).toBeTruthy()
    expect(rows.length).toBeGreaterThanOrEqual(150)
    expect(rows.every((r) => ko.championsByKey.has(r.key))).toBe(true)
    expect(new Set(rows.map((r) => r.key)).size).toBe(rows.length)
    const order = rows.map((r) => 'SABCD'.indexOf(r.tier))
    expect(order.every((t, i) => t >= 0 && (i === 0 || t >= order[i - 1]!))).toBe(true)
    for (const r of rows) {
      expect(r.score).toBeGreaterThanOrEqual(0.2)
      expect(r.score).toBeLessThanOrEqual(0.8)
      expect(r.sub).toBeGreaterThanOrEqual(0)
      expect(r.sub).toBeLessThanOrEqual(1)
      expect([0, 2]).toContain(r.spells.length)
      expect(r.build.length).toBeLessThanOrEqual(6)
      expect(new Set(r.build).size).toBe(r.build.length)
      expect(r.situational.some((id) => r.build.includes(id))).toBe(false)
      for (const [idx, win, tier] of r.augments) {
        expect(ko.tierlist.augIds[idx]).toBeDefined()
        expect(Number.isInteger(win)).toBe(true)
        expect(tier).toBeGreaterThanOrEqual(1)
        expect(tier).toBeLessThanOrEqual(4)
      }
    }
  })
})
