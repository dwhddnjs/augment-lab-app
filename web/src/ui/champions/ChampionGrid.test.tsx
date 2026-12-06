import { renderToString } from 'react-dom/server'
import { expect, test, vi } from 'vitest'
import { loadGameData } from '../../core/data/load.ts'
import { ChampionGrid, filterChampions } from './ChampionGrid.tsx'

vi.mock('../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
const ko = await loadGameData('ko')
const en = await loadGameData('en')

test('정렬: 로케일 localeCompare, 원본 배열은 그대로', () => {
  const names = filterChampions(ko.champions, null, '', 'ko').map((c) => c.name)
  expect(names).toHaveLength(ko.champions.length)
  expect(names).toEqual([...names].sort((a, b) => a.localeCompare(b, 'ko')))
  expect(names[0]).toBe('가렌')
  expect(filterChampions(en.champions, null, '', 'en')[0]!.name).toBe('Aatrox')
})

test('필터: 초성 검색·역할·둘 다', () => {
  expect(filterChampions(ko.champions, null, 'ㄱㄹ', 'ko').map((c) => c.name)).toContain('가렌')
  const tanks = filterChampions(ko.champions, 'Tank', '', 'ko')
  expect(tanks.length).toBeGreaterThan(0)
  expect(tanks.every((c) => c.tags.includes('Tank'))).toBe(true)
  expect(filterChampions(ko.champions, 'Marksman', 'ㄱㄹ', 'ko').map((c) => c.name)).not.toContain('가렌')
})

test('렌더: 칩 7개(전체 활성), 칸마다 버튼, 선택은 aria-pressed', () => {
  const garen = ko.champions.find((c) => c.name === '가렌')!
  const html = renderToString(<ChampionGrid selectedId={garen.id} onSelect={() => {}} />)
  expect(html.match(/<button/g)).toHaveLength(7 + ko.champions.length)
  expect(html).toMatch(/aria-pressed="true" aria-label="전체"/)
  expect(html).toContain('npe-ft-role-icon-tank.png')
  expect(html.match(/aria-pressed="true"/g)).toHaveLength(2)
  expect(html).toContain('챔피언 검색 (초성 가능)')
  const noRoles = renderToString(<ChampionGrid selectedId={null} onSelect={() => {}} roles={false} />)
  expect(noRoles.match(/<button/g)).toHaveLength(ko.champions.length)
})
