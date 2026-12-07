// 로케일은 경로가 정한다: / = ko, /en = en
export type Locale = 'ko' | 'en'
export const LOCALES: readonly Locale[] = ['ko', 'en']

/** 경로 파라미터 → 로케일. 'en'만 영어, 나머지(없음 포함)는 한국어 */
export const toLocale = (param: string | undefined): Locale => (param === 'en' ? 'en' : 'ko')

/** 로케일 → 경로 파라미터. 한국어는 접두어가 없다 */
export const localeParam = (locale: Locale): string | undefined => (locale === 'en' ? 'en' : undefined)
