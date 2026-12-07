import { expect, test } from 'vitest'
import type { SavedBuild } from '../../core/storage/builds.ts'
import { cardWidthFor, filterBuilds } from './BuildListPage.tsx'

const b = (id: string, createdAt: string, augmentIds: string[] = [], custom?: boolean) => ({ id, createdAt, augmentIds, custom }) as unknown as SavedBuild

test('filterBuilds: 전체·최근 7일·프리즘·커스텀', () => {
  const now = new Date(2026, 11, 7, 12)
  const list = [b('a', new Date(2026, 11, 6).toISOString(), ['p1']), b('b', new Date(2026, 10, 20).toISOString(), ['x'], true)]
  const prism = new Set(['p1'])
  expect(filterBuilds(list, 'all', prism, now).map((x) => x.id)).toEqual(['a', 'b'])
  expect(filterBuilds(list, 'week', prism, now).map((x) => x.id)).toEqual(['a'])
  expect(filterBuilds(list, 'prismatic', prism, now).map((x) => x.id)).toEqual(['a'])
  expect(filterBuilds(list, 'custom', prism, now).map((x) => x.id)).toEqual(['b'])
})

test('cardWidthFor: 모바일 2열 = (폭 − 12) / 2, 데스크톱은 200 이상으로 채운다', () => {
  expect(cardWidthFor(358, 390)).toBe(173)
  expect(cardWidthFor(1136, 1440)).toBeCloseTo((1136 - 12 * 4) / 5, 1)
  expect(cardWidthFor(400, 800)).toBe(194)
})
