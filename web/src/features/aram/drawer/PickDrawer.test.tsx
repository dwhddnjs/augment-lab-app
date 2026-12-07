import { renderToString } from 'react-dom/server'
import { beforeAll, expect, test, vi } from 'vitest'
import { gameData, loadGameData } from '../../../core/data/load.ts'
import { PickDrawerContent } from './PickDrawer.tsx'

vi.mock('../../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
beforeAll(() => loadGameData('ko'))

const count = (html: string, needle: string) => html.split(needle).length - 1

test('고른 증강 n/6 — 빈 칸을 6까지 채우고, 넘치면 늘어난다·전환 이름', () => {
  const pool = gameData('ko').augmentPool
  const picked = [{ ...pool[0]!, transmuted: true }, pool[1]!, pool[2]!]
  const html = renderToString(<PickDrawerContent picked={picked} />)
  expect(html).toContain('증강 3/6')
  expect(html).toContain(`전환: ${pool[0]!.name}`)
  expect(count(html, 'data-theme="dark"')).toBe(3) // 타일
  expect(count(html, 'class="_empty')).toBe(3)

  const many = renderToString(<PickDrawerContent picked={pool.slice(0, 7)} />)
  expect(count(many, 'data-theme="dark"')).toBe(7)
  expect(count(many, 'class="_empty')).toBe(0)
})

test('챔피언 요약·헤드라이너 요약', () => {
  const champ = gameData('ko').champions[0]!
  const html = renderToString(<PickDrawerContent championId={champ.id} headliner={{ id: 'kda', skills: [], stickers: [] }} />)
  expect(html).toContain(champ.name)
  expect(html).toContain('체력')
  expect(html).toContain('헤드라이너')
  // 헤드라이너가 없으면 요약 없음
  expect(renderToString(<PickDrawerContent />)).not.toContain('헤드라이너')
})
