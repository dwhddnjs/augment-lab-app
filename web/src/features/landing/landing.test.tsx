import { renderToString } from 'react-dom/server'
import { beforeAll, expect, test, vi } from 'vitest'
import { loadGameData } from '../../core/data/load.ts'
import { LandingPage } from './LandingPage.tsx'

vi.mock('../../app/nav.tsx', () => ({
  useLocale: () => 'ko',
  useAppNav: () => ({ launch: () => {}, go: () => {} }),
  AppLink: ({ to, champion, ...rest }: { to: string; champion?: string }) => (
    <a href={to.replace('$champion', (champion ?? '').toLowerCase())} {...(rest as object)} />
  ),
}))
vi.mock('../../infra/settings/settings.ts', () => ({ useSetLocale: () => () => {} }))

beforeAll(() => loadGameData('ko'))

test('h1 하나·히어로 카드 3장·헤드라이너 13종·S티어 링크·다른 언어 링크', () => {
  const html = renderToString(<LandingPage />)
  expect(html.match(/<h1/g)).toHaveLength(1)
  expect(html.match(/role="img"/g)).toHaveLength(3)
  expect(html.match(/로 시작"/g)?.length).toBe(13)
  expect(html).toContain('href="/tierlist/')
  expect(html).toContain('href="/en"')
})

test('FAQ JSON-LD가 화면의 질문·답과 같다', () => {
  const html = renderToString(<LandingPage />)
  const ld = JSON.parse(html.match(/<script type="application\/ld\+json">(.*?)<\/script>/)?.[1] ?? '{}'.replace(/\\u003c/g, '<'))
  expect(ld['@type']).toBe('FAQPage')
  expect(ld.mainEntity).toHaveLength(4)
  for (const q of ld.mainEntity) {
    expect(html).toContain(`<summary>${q.name}</summary>`)
    expect(q.acceptedAnswer.text).not.toContain('{')
  }
})
