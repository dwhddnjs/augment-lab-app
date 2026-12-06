// 테마 설정값(theme:v1) — 앱과 같은 문자열. 웹 기본은 dark.
export type ThemePreference = 'system' | 'light' | 'dark'
export type ThemeMode = 'light' | 'dark'

export const THEME_KEY = 'theme:v1'
export const LOCALE_KEY = 'locale:v1'

/** 저장된 문자열 → 설정값. 모르는 값·없음은 dark */
export const parseTheme = (raw: string | null): ThemePreference =>
  raw === 'system' || raw === 'light' ? raw : 'dark'

/** 'system'이면 OS 값(light 여부)을 따른다 */
export const resolveTheme = (pref: ThemePreference, systemLight: boolean): ThemeMode =>
  pref === 'system' ? (systemLight ? 'light' : 'dark') : pref
