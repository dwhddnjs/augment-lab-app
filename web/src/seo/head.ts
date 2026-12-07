// 라우트마다 <head> 메타 — 라우트 파일은 headFor만 부른다.
// 공개 페이지: title·description·canonical·hreflang(ko·en·x-default)·OG·Twitter·JSON-LD. 앱 화면: title + noindex.
// 데이터는 로케일 레이아웃(beforeLoad)이 먼저 받아 두므로 gameData로 동기로 읽는다.
import { gameData, type GameData } from '../core/data/load.ts'
import type { Locale } from '../core/data/locale.ts'
import { augmentDisplayName } from '../core/data/models.ts'
import { L10n } from '../core/settings/l10n.ts'
import { cleanAugmentDescription, fillFirst } from '../core/text/augment-text.ts'
import { jsonLdScript, type JsonLdNode } from './JsonLd.tsx'
import { STORE, SITE, absolute, alternates, championSlug, localePath } from './site.ts'

export type RouteKey =
  | 'landing' | 'home' | 'tierlist' | 'tierlist-champion' | 'augments' | 'augment'
  | 'builds' | 'build' | 'mypage' | 'data' | 'draft-aram' | 'draft-items' | 'draft-custom'

export type HeadCtx = { locale: Locale; params?: Record<string, string | undefined> }

type Head = {
  meta: Array<Record<string, string>>
  links?: Array<Record<string, string>>
  scripts?: Array<{ type: string; children: string }>
}

const L = L10n({
  ko: {
    brand: '증강연구소',
    landingTitle: '증강연구소 — 칼바람 증강 드래프트·티어리스트',
    landingDesc: '칼바람 나락 아수라장(증바람) 증강 드래프트 연습, 챔피언별 증강·아이템 티어리스트, 증강 도감. iOS·Android 앱 증강연구소를 웹에서 그대로.',
    homeTitle: '칼바람 증강 드래프트',
    homeDesc: '헤드라이너와 함께 칼바람 증강 드래프트를 연습하고, 최근 빌드와 지금 S티어 증강을 확인하세요.',
    tierlistTitle: '칼바람 증강 티어리스트 (패치 {patch})',
    tierlistDesc: '패치 {patch} 칼바람(아수라장) 챔피언 {n}명의 증강·아이템 티어. 챔피언마다 S~D 티어 증강과 템트리를 확인하세요.',
    championTitle: '{name} 칼바람 증강·템트리',
    championDesc: '{name} 칼바람(증바람) 추천 증강과 아이템 티어 — 패치 {patch} 통계 기준. 등급별 증강과 함께 쓰기 좋은 아이템을 한눈에.',
    augmentsTitle: '칼바람 증강 도감',
    augmentsDesc: '칼바람(아수라장) 증강 {n}개의 효과와 등급(실버·골드·프리즘). 증강마다 잘 맞는 챔피언을 확인하세요.',
    augmentTitle: '{name} 칼바람 증강',
    tierlist: '티어리스트',
    augments: '증강 도감',
    builds: '내 빌드',
    build: '빌드',
    mypage: '마이페이지',
    data: '데이터 관리',
    'draft-aram': '칼바람 드래프트',
    'draft-items': '아이템 선택',
    'draft-custom': '커스텀 빌드',
  },
  en: {
    brand: 'Augment Lab',
    landingTitle: 'Augment Lab — ARAM Mayhem augment draft & tier list',
    landingDesc: 'Practice ARAM Mayhem augment drafts, browse champion augment and item tier lists, and look up every augment. The Augment Lab iOS & Android app, on the web.',
    homeTitle: 'ARAM Mayhem augment draft',
    homeDesc: 'Practice ARAM Mayhem augment drafts with headliners, and check your recent builds and the current S-tier augments.',
    tierlistTitle: 'ARAM Mayhem augment tier list (patch {patch})',
    tierlistDesc: 'Augment and item tiers for {n} champions in ARAM Mayhem, patch {patch}. See S to D tier augments and item builds for every champion.',
    championTitle: '{name} ARAM Mayhem augments & build',
    championDesc: 'Best ARAM Mayhem augments and item tiers for {name}, from patch {patch} stats. Augments by tier and the items that go with them.',
    augmentsTitle: 'ARAM Mayhem augments',
    augmentsDesc: 'Effects and rarity (Silver, Gold, Prismatic) of all {n} ARAM Mayhem augments, with the champions each one fits.',
    augmentTitle: '{name} ARAM Mayhem augment',
    tierlist: 'Tier List',
    augments: 'Augments',
    builds: 'My Builds',
    build: 'Build',
    mypage: 'My Page',
    data: 'Data',
    'draft-aram': 'ARAM Draft',
    'draft-items': 'Items',
    'draft-custom': 'Custom Build',
  },
})

/** 앱 화면 → 로케일 없는 경로. 이 화면들은 noindex */
const APP_ROUTES = {
  builds: '/builds',
  build: '/build',
  mypage: '/mypage',
  data: '/mypage/data',
  'draft-aram': '/draft/aram',
  'draft-items': '/draft/items',
  'draft-custom': '/draft/custom',
} as const

const DESC_MAX = 155
const clip = (s: string) => {
  const one = s.replace(/\s+/g, ' ').trim()
  return one.length > DESC_MAX ? `${one.slice(0, DESC_MAX - 1)}…` : one
}
const fill = (s: string, vars: Record<string, string | number>) =>
  Object.entries(vars).reduce((acc, [k, v]) => fillFirst(acc, `{${k}}`, String(v)), s)

/** 공개 페이지 한 장의 재료 */
type Page = { path: string; title: string; description: string; jsonLd: JsonLdNode[] }

export function headFor(route: RouteKey, ctx: HeadCtx): Head {
  const { locale } = ctx
  const t = L.t(locale)
  const brand = t('brand')

  if (route in APP_ROUTES) {
    const name = t(route as keyof typeof APP_ROUTES)
    return { meta: [{ title: `${name} — ${brand}` }, { name: 'robots', content: 'noindex' }] }
  }

  const page = publicPage(route, ctx)
  if (!page) return { meta: [{ title: brand }, { name: 'robots', content: 'noindex' }] } // 모르는 챔피언·증강 → 404 화면
  const url = absolute(localePath(locale, page.path))
  const image = `${SITE}/og/${locale}.png`
  const meta: Head['meta'] = [
    { title: page.title },
    { name: 'description', content: page.description },
    { property: 'og:type', content: 'website' },
    { property: 'og:site_name', content: brand },
    { property: 'og:title', content: page.title },
    { property: 'og:description', content: page.description },
    { property: 'og:url', content: url },
    { property: 'og:image', content: image },
    { property: 'og:image:width', content: '1024' },
    { property: 'og:image:height', content: '500' },
    { property: 'og:locale', content: locale === 'en' ? 'en_US' : 'ko_KR' },
    { property: 'og:locale:alternate', content: locale === 'en' ? 'ko_KR' : 'en_US' },
    { name: 'twitter:card', content: 'summary_large_image' },
    { name: 'twitter:title', content: page.title },
    { name: 'twitter:description', content: page.description },
    { name: 'twitter:image', content: image },
  ]
  if (route === 'landing') meta.push(...verificationMeta())
  return {
    meta,
    links: [
      { rel: 'canonical', href: url },
      ...alternates(page.path).map((a) => ({ rel: 'alternate', hrefLang: a.hreflang, href: a.href })),
    ],
    scripts: page.jsonLd.map(jsonLdScript),
  }
}

function publicPage(route: RouteKey, { locale, params }: HeadCtx): Page | null {
  const t = L.t(locale)
  const brand = t('brand')
  const titled = (s: string) => `${s} — ${brand}`
  const data = gameData(locale)
  const patch = data.tierlist.patch
  const crumb = (...items: Array<[name: string, path: string]>) => breadcrumb(locale, [[brand, '/'], ...items])

  switch (route) {
    case 'landing':
      return { path: '/', title: t('landingTitle'), description: t('landingDesc'), jsonLd: siteNodes(locale) }
    case 'home':
      return { path: '/home', title: titled(t('homeTitle')), description: t('homeDesc'), jsonLd: [] }
    case 'tierlist':
      return {
        path: '/tierlist',
        title: titled(fill(t('tierlistTitle'), { patch })),
        description: fill(t('tierlistDesc'), { patch, n: data.champions.length }),
        jsonLd: [crumb([t('tierlist'), '/tierlist'])],
      }
    case 'tierlist-champion': {
      const champ = championBySlug(data, params?.champion)
      if (!champ) return null
      const path = `/tierlist/${championSlug(champ.id)}`
      return {
        path,
        title: titled(fill(t('championTitle'), { name: champ.name })),
        description: clip(fill(t('championDesc'), { name: champ.name, patch })),
        jsonLd: [crumb([t('tierlist'), '/tierlist'], [champ.name, path])],
      }
    }
    case 'augments':
      return {
        path: '/augments',
        title: titled(t('augmentsTitle')),
        description: fill(t('augmentsDesc'), { n: data.augmentPool.length }),
        jsonLd: [crumb([t('augments'), '/augments'])],
      }
    case 'augment': {
      const aug = data.augmentPool.find((a) => a.id === params?.id)
      if (!aug) return null
      const name = augmentDisplayName(aug, locale)
      const path = `/augments/${aug.id}`
      return {
        path,
        title: titled(fill(t('augmentTitle'), { name })),
        description: clip(cleanAugmentDescription(aug.description) || fill(t('augmentTitle'), { name })),
        jsonLd: [crumb([t('augments'), '/augments'], [name, path])],
      }
    }
    default:
      return null
  }
}

const championBySlug = (data: GameData, slug: string | undefined) =>
  slug === undefined ? undefined : data.champions.find((c) => championSlug(c.id) === slug)

function breadcrumb(locale: Locale, items: Array<[name: string, path: string]>): JsonLdNode {
  return {
    '@type': 'BreadcrumbList',
    itemListElement: items.map(([name, path], i) => ({
      '@type': 'ListItem',
      position: i + 1,
      name,
      item: absolute(localePath(locale, path)),
    })),
  }
}

/** 랜딩: 사이트와 앱 */
function siteNodes(locale: Locale): JsonLdNode[] {
  const t = L.t(locale)
  const url = absolute(localePath(locale, '/'))
  return [
    {
      '@type': 'WebSite',
      name: t('brand'),
      alternateName: locale === 'en' ? '증강연구소' : 'Augment Lab',
      url,
      inLanguage: locale,
    },
    {
      '@type': 'MobileApplication',
      name: t('brand'),
      operatingSystem: 'iOS, Android',
      applicationCategory: 'GameApplication',
      description: t('landingDesc'),
      url,
      installUrl: [STORE.ios, STORE.android],
      offers: { '@type': 'Offer', price: '0', priceCurrency: locale === 'en' ? 'USD' : 'KRW' },
    },
  ]
}

/** 검색 등록 소유확인 — 빌드 환경변수가 있을 때만(랜딩에만 단다) */
function verificationMeta(): Array<Record<string, string>> {
  const env = import.meta.env as Record<string, string | undefined>
  const pairs: Array<[name: string, value: string | undefined]> = [
    ['google-site-verification', env.VITE_GOOGLE_SITE_VERIFICATION],
    ['naver-site-verification', env.VITE_NAVER_SITE_VERIFICATION],
    ['msvalidate.01', env.VITE_BING_SITE_VERIFICATION],
  ]
  return pairs.filter(([, v]) => v).map(([name, content]) => ({ name, content: content! }))
}
