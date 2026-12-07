import { renderToString } from 'react-dom/server'
import { beforeAll, expect, test, vi } from 'vitest'
import { gameData, loadGameData } from '../../../core/data/load.ts'
import { TopTierSection } from '../top-tier/TopTierSection.tsx'
import { TierlistPage } from './TierlistPage.tsx'

vi.mock('../../../app/nav.tsx', () => ({
  useLocale: () => 'ko',
  useAppNav: () => ({ go: () => {} }),
  AppLink: ({ champion, to: _, ...rest }: { champion: string; to: string }) => <a href={`/tierlist/${champion.toLowerCase()}`} {...rest} />,
}))

beforeAll(() => loadGameData('ko'))

test('tierlist: 모든 챔피언이 티어 섹션 안의 링크로 나오고 출처가 치환된다', () => {
  const html = renderToString(<TierlistPage />)
  const rows = gameData('ko').tierlist.aram.filter((r) => gameData('ko').championsByKey.has(r.key))
  expect(html.match(/href="\/tierlist\//g)?.length).toBe(rows.length)
  expect(html).toContain(`패치 ${gameData('ko').tierlist.patch}`)
  expect(html).not.toContain('{date}')
})

test('top-tier: S티어만', () => {
  const html = renderToString(<TopTierSection />)
  const s = gameData('ko').tierlist.aram.filter((r) => r.tier === 'S' && gameData('ko').championsByKey.has(r.key))
  expect(html.match(/href="\/tierlist\//g)?.length).toBe(s.length)
  expect(html).toContain('지금 S티어')
})
