import { beforeAll, expect, test } from 'vitest'
import { gameData, loadGameData } from '../../core/data/load.ts'
import { championFits, filterAugments, sortAugments } from './augments.ts'

beforeAll(() => loadGameData('ko'))

test('augments: 프리즘 → 골드 → 실버 순, 필터·초성 검색', () => {
  const list = sortAugments(gameData('ko').augmentPool, 'ko')
  const order = list.map((a) => a.rarity)
  expect(order.indexOf('silver')).toBeGreaterThan(order.lastIndexOf('gold'))
  expect(order.indexOf('gold')).toBeGreaterThan(order.lastIndexOf('prismatic'))
  expect(filterAugments(list, 'gold', '').every((a) => a.rarity === 'gold')).toBe(true)
  const first = list[0]!
  expect(filterAugments(list, 'all', first.name)).toContain(first)
  expect(filterAugments(list, 'all', 'zzzz')).toEqual([])
})

test('augments: 잘 맞는 챔피언은 그 증강을 추천한 행만, 티어 순', () => {
  const d = gameData('ko')
  const id = d.augmentPool.find((a) => championFits(a.id, d).length > 1)!.id
  const fits = championFits(id, d)
  const tiers = fits.map((f) => 'SABCD'.indexOf(f.tier))
  expect([...tiers].sort((a, b) => a - b)).toEqual(tiers)
  expect(fits.every((f) => f.winRate >= 0 && f.winRate <= 1)).toBe(true)
  expect(championFits('nope', d)).toEqual([])
})
