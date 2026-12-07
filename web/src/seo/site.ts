// 사이트 주소·스토어 링크·로케일 경로 — 브라우저·빌드(vite.config)·check-dist가 함께 쓴다(의존성 없음).
// 도메인을 사면 SITE만 바꾸고 옛 주소는 301로 옮긴다.
export const SITE = 'https://augmentlab.pages.dev'

export const STORE = {
  ios: 'https://apps.apple.com/kr/app/id6783073993',
  android: 'https://play.google.com/store/apps/details?id=com.porcana',
} as const

type Locale = 'ko' | 'en'

/** 로케일 없는 경로('/tierlist') → 그 로케일의 경로. 한국어는 접두어 없음, 트레일링 슬래시 없음 */
export const localePath = (locale: Locale, path: string): string =>
  locale === 'ko' ? path : path === '/' ? '/en' : `/en${path}`

/** 절대 주소 — canonical·hreflang·sitemap이 같은 값을 쓴다 */
export const absolute = (path: string): string => SITE + path

/** 티어리스트 챔피언 주소의 slug = DDragon id 소문자 */
export const championSlug = (id: string): string => id.toLowerCase()

/** hreflang 묶음 — 페이지 <link>와 sitemap이 같은 값을 쓴다 */
export const alternates = (path: string) => [
  { hreflang: 'ko', href: absolute(localePath('ko', path)) },
  { hreflang: 'en', href: absolute(localePath('en', path)) },
  { hreflang: 'x-default', href: absolute(localePath('ko', path)) },
]
