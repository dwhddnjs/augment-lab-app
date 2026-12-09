import { beforeAll, describe, expect, it } from 'vitest'
import { loadGameData } from '../core/data/load.ts'
import { headFor } from './head.ts'
import { indexablePaths, prerenderPages } from './prerender-pages.ts'

beforeAll(async () => {
  await Promise.all([loadGameData('ko'), loadGameData('en')])
})

const link = (h: ReturnType<typeof headFor>, rel: string, lang?: string) =>
  h.links?.find((l) => l.rel === rel && (lang === undefined || l.hrefLang === lang))?.href

describe('headFor', () => {
  it('영어 챔피언 페이지: canonical·hreflang 3종·OG·이동 경로', () => {
    const h = headFor('tierlist-champion', { locale: 'en', params: { champion: 'aatrox' } })
    expect(link(h, 'canonical')).toBe('https://augmentlab.pages.dev/en/tierlist/aatrox')
    expect(link(h, 'alternate', 'ko')).toBe('https://augmentlab.pages.dev/tierlist/aatrox')
    expect(link(h, 'alternate', 'x-default')).toBe('https://augmentlab.pages.dev/tierlist/aatrox')
    expect(h.meta.find((m) => m.property === 'og:image')?.content).toBe('https://augmentlab.pages.dev/og/en.png')
    expect(h.meta[0]!.title).toContain('Aatrox')
    expect(h.scripts?.[0]?.children).toContain('"BreadcrumbList"')
  })

  it('모르는 챔피언·증강 → noindex, canonical 없음', () => {
    for (const h of [
      headFor('tierlist-champion', { locale: 'ko', params: { champion: 'nobody' } }),
      headFor('augment', { locale: 'ko', params: { id: 'nope' } }),
    ]) {
      expect(h.meta).toContainEqual({ name: 'robots', content: 'noindex' })
      expect(link(h, 'canonical')).toBeUndefined()
    }
  })

  it('앱 화면은 noindex', () => {
    expect(headFor('draft-aram', { locale: 'ko' }).meta).toContainEqual({ name: 'robots', content: 'noindex' })
  })

  it('설명은 155자 이내, 마크업 없음', () => {
    for (const p of indexablePaths().filter((x) => x.startsWith('/augments/'))) {
      const d = headFor('augment', { locale: 'ko', params: { id: p.split('/')[2] } }).meta.find((m) => m.name === 'description')!.content!
      expect(d.length).toBeLessThanOrEqual(155)
      expect(d).not.toMatch(/[<>@{}|]/)
    }
  })

  it('JSON-LD에 </script>가 생기지 않는다', () => {
    expect(headFor('landing', { locale: 'ko' }).scripts!.every((s) => !s.children.includes('<'))).toBe(true)
  })
})

describe('prerenderPages', () => {
  it('챔피언 173×2·증강 234×2·정적 4×2 색인 + 앱 7×2·404×2', () => {
    const pages = prerenderPages()
    expect(pages.filter((p) => !p.sitemap?.exclude)).toHaveLength((4 + 173 + 234) * 2)
    expect(pages.filter((p) => p.sitemap?.exclude)).toHaveLength(7 * 2 + 2)
    expect(new Set(pages.map((p) => p.path)).size).toBe(pages.length)
  })
})
