// 프리렌더할 경로와 sitemap 메타. vite.config가 빌드 때 읽고, check-dist가 결과를 대조한다.
// 앱 화면(ssr:false)도 굽는다 — 빈 셸 HTML이 있어야 그 주소로 바로 들어와도 열린다. sitemap에서는 뺀다.
// Node(설정 로딩)에서 돌므로 @data 별칭 대신 저장소 JSON을 상대 경로로 읽는다.
import champions from '../../../data/champions.ko.json' with { type: 'json' }
import augments from '../../../data/augments.ko.json' with { type: 'json' }
import version from '../../../data/version.json' with { type: 'json' }
import { alternates, championSlug, localePath } from './site.ts'

const LOCALES = ['ko', 'en'] as const
/** 색인할 정적 경로(로케일 없는 꼴) */
const PUBLIC = ['/', '/home', '/tierlist', '/augments']
/** 앱 화면 — noindex, sitemap 제외 */
const APP = ['/builds', '/build', '/mypage', '/mypage/data', '/draft/aram', '/draft/items', '/draft/custom']

export type PrerenderPage = {
  path: string
  sitemap?: { exclude?: boolean; lastmod?: string; alternateRefs?: Array<{ href: string; hreflang: string }> }
}

/** 색인할 경로(로케일 없는 꼴): 정적 4 + 챔피언 172 + 칼바람 증강 233 */
export function indexablePaths(): string[] {
  return [
    ...PUBLIC,
    ...champions.map((c) => `/tierlist/${championSlug(c.id)}`),
    ...augments.filter((a) => a.modes.includes('aram')).map((a) => `/augments/${a.id}`),
  ]
}

export function prerenderPages(): PrerenderPage[] {
  const lastmod = version.generatedAt
  const indexed = indexablePaths().flatMap((p) =>
    LOCALES.map((l) => ({ path: localePath(l, p), sitemap: { lastmod, alternateRefs: alternates(p) } })),
  )
  const app = APP.flatMap((p) => LOCALES.map((l) => ({ path: localePath(l, p), sitemap: { exclude: true } })))
  // /404 → 404.html: Cloudflare Pages가 없는 주소에 가장 가까운 404.html을 404로 내준다.
  // /en/* 은 en/404.html — 없으면 ko 404.html이 en으로 hydrate 되며 텍스트 불일치(React 오류 418)가 난다
  const notFound = LOCALES.map((l) => ({ path: localePath(l, '/404'), sitemap: { exclude: true } }))
  return [...indexed, ...app, ...notFound]
}
