import { renderToString } from 'react-dom/server'
import { beforeAll, expect, test, vi } from 'vitest'
import { gameData, loadGameData } from '../../../core/data/load.ts'
import { augmentGroups, findTierRow } from '../../../core/tierlist/tiers.ts'
import { PREVIEW_COUNT, TierlistChampionPage } from './TierlistChampionPage.tsx'

vi.mock('@tanstack/react-router', () => ({
  notFound: () => new Error('notFound'),
  useRouter: () => ({ history: { canGoBack: () => false, back: () => {} } }),
}))
vi.mock('../../../app/nav.tsx', () => ({
  useLocale: () => 'ko',
  championSlug: (id: string) => id.toLowerCase(),
  useAppNav: () => ({ go: () => {}, startAram: () => {} }),
  AppLink: ({ to, id, ...rest }: { to: string; id?: string; children?: unknown }) => (
    <a href={to.replace('$id', id ?? '')} {...(rest as object)} />
  ),
}))

beforeAll(() => loadGameData('ko'))

test('헤더·그룹마다 6개 미리보기·카드는 증강 도감 링크', () => {
  const champ = gameData('ko').champions.find((c) => c.id === 'Yasuo')!
  const row = findTierRow(gameData('ko').tierlist.aram, champ.key)!
  const groups = augmentGroups(row, gameData('ko'))
  const html = renderToString(<TierlistChampionPage slug="yasuo" />)
  expect(html).toContain(`<h1 class="t-heading`)
  expect(html).toContain(champ.name)
  const cards = html.match(/href="\/augments\//g) ?? []
  expect(cards).toHaveLength(groups.reduce((n, g) => n + Math.min(g.list.length, PREVIEW_COUNT), 0))
  expect(html).toContain('모든 증강 보기')
})

test('모르는 slug → notFound', () => {
  expect(() => renderToString(<TierlistChampionPage slug="nobody" />)).toThrow('notFound')
})
