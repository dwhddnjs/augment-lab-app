// pct 골든은 iOS TierlistTests(node `(n*100).toFixed(1)`)와 같다. 섹션·그룹은 원본 JSON에서 따로 다시 계산해 비교한다(RN check-tierlist.ts).
import { describe, expect, it } from 'vitest'
import { loadGameData } from '../data/load.ts'
import { augmentGroups, augTierOf, COLUMNS, findTierRow, formatSource, pct, TIERS, tierSections } from './tiers.ts'

describe('티어 기본', () => {
  it.each([
    [0.583, '58.3%'], [0.1164, '11.6%'], [0.1225, '12.3%'], [0.0725, '7.2%'], [0.0005, '0.1%'], [0.99999, '100.0%'],
    [0, '0.0%'], [1, '100.0%'], [0.5555, '55.5%'], [0.12345, '12.3%'], [0.814, '81.4%'],
  ])('pct(%d) = %s', (n, expected) => {
    expect(pct(n)).toBe(expected)
  })

  it('augTierOf', () => {
    expect([0, 1, 2, 3, 4, 5].map(augTierOf)).toEqual(['D', 'S', 'A', 'B', 'C', 'D'])
  })

  it('formatSource는 처음 한 번만, findTierRow', async () => {
    const f = (await loadGameData('ko')).tierlist
    expect(formatSource('{patch} · {date} · {patch}', f)).toBe(`${f.patch} · ${f.date} · {patch}`)
    expect(findTierRow(f.aram, f.aram[3]!.key)).toBe(f.aram[3])
    expect(findTierRow(f.aram, 'nope')).toBeUndefined()
  })
})

describe('tierSections', () => {
  it('모든 행을 순서대로 덮고, 섹션마다 한 티어·COLUMNS열 이하', async () => {
    const rows = (await loadGameData('ko')).tierlist.aram
    const sections = tierSections(rows)
    expect(sections.map((s) => s.tier)).toEqual(TIERS.filter((t) => rows.some((r) => r.tier === t)))
    expect(sections.flatMap((s) => s.rows.flat())).toEqual(rows)
    for (const s of sections) expect(s.rows.every((r) => r.length <= COLUMNS && r.every((x) => x.tier === s.tier))).toBe(true)
  })

  it('검색은 숨기기만 하고 티어는 그대로, 결과 0이면 섹션 0', async () => {
    const rows = (await loadGameData('ko')).tierlist.aram
    const target = rows.at(-1)!
    expect(tierSections(rows, (r) => r.key === target.key)).toEqual([{ tier: target.tier, rows: [[target]] }])
    expect(tierSections(rows, () => false)).toEqual([])
  })
})

describe('augmentGroups', () => {
  it('희귀도 prismatic→gold→silver, 그룹 안은 소스 티어 오름차순 안정 정렬, 풀 밖 제외', async () => {
    const d = await loadGameData('ko')
    const pool = new Set(d.augmentPool.map((a) => a.id))
    for (const row of d.tierlist.aram) {
      const groups = augmentGroups(row, d)
      expect(groups.map((g) => g.rarity)).toEqual(['prismatic', 'gold', 'silver'].filter((r) => groups.some((g) => g.rarity === r)))
      for (const g of groups) {
        const expected = row.augments
          .map(([idx, , tier], i) => ({ id: d.tierlist.augIds[idx]!, tier, i }))
          .filter((e) => pool.has(e.id) && d.augmentsById.get(e.id)!.rarity === g.rarity)
          .sort((a, b) => a.tier - b.tier || a.i - b.i)
          .map((e) => e.id)
        expect(g.list.map((x) => x.augment.id)).toEqual(expected)
      }
    }
    expect(augmentGroups(undefined, d)).toEqual([])
  })
})

describe('tierlist-items 이름 사전', () => {
  it('ko·en 모두 이름이 있고, 사전 = 행들이 참조하는 build·situational id 전부', async () => {
    const [ko, en] = await Promise.all([loadGameData('ko'), loadGameData('en')])
    expect([...ko.tierlistItems, ...en.tierlistItems].every((i) => i.name && i.iconPath)).toBe(true)
    const referenced = new Set(ko.tierlist.aram.flatMap((r) => [...r.build, ...r.situational]))
    expect([...ko.tierItemsById.keys()].sort()).toEqual([...referenced].sort())
    expect([...en.tierItemsById.keys()].sort()).toEqual([...referenced].sort())
  })
})
