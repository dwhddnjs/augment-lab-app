// 번역 사전(storage.md §5 번역 패턴) — 파일 상단에 두고 화면에서 꺼낸다.
//   const L = L10n({ ko: { title: '홈' }, en: { title: 'Home' } })
//   const t = L.t(useLocale());  t('title')
// en이 정본(키 전부), ko는 빠져도 된다. 키가 없으면 en → '' 순으로 폴백.
import type { Locale } from '../data/locale.ts'

export function L10n<const E extends Record<string, string>>(dict: { ko: Partial<Record<keyof E, string>>; en: E }) {
  return {
    t:
      (locale: Locale) =>
      (key: keyof E & string): string =>
        dict[locale]?.[key] ?? dict.en[key] ?? '',
  }
}
