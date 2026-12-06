// 테마·로케일 설정 저장(storage.md §5). kv 위의 외부 스토어 + useSyncExternalStore.
// 로케일은 경로가 정한다(app/nav의 useLocale). 여기 locale:v1은 앱과 맞춘 저장값일 뿐 리다이렉트에 쓰지 않는다.
import { useSyncExternalStore } from 'react'
import { useNavigate } from '@tanstack/react-router'
import { localeParam, toLocale, type Locale } from '../../core/data/locale.ts'
import { LOCALE_KEY, THEME_KEY, parseTheme, resolveTheme, type ThemePreference } from '../../core/settings/theme.ts'
import { kv as defaultKv, type Kv, type KvResult } from '../kv.ts'

export type Setting<T extends string> = {
  get(): T
  /** 저장하고 구독자에게 알린다. 쓰기 실패면 결과로 돌려준다(값은 저장된 쪽으로 남는다) */
  set(value: T): KvResult<void>
  subscribe(onChange: () => void): () => void
  /** 같은 탭에서 저장소를 직접 바꾼 뒤(초기화·복원) 다시 읽게 한다 */
  notify(): void
}

export function createSetting<T extends string>(kv: Kv, key: string, parse: (raw: string | null) => T): Setting<T> {
  let last: T | undefined // 읽기 오류면 마지막 값을 유지한다
  const listeners = new Set<() => void>()
  const notify = () => listeners.forEach((l) => l())
  return {
    get() {
      const r = kv.get(key)
      if (r.ok) last = parse(r.value)
      return last ?? parse(null)
    },
    set(value) {
      const r = kv.set(key, value)
      if (r.ok) last = value
      notify()
      return r
    },
    subscribe(onChange) {
      listeners.add(onChange)
      const off = kv.subscribe(key, onChange)
      return () => {
        listeners.delete(onChange)
        off()
      }
    },
    notify,
  }
}

export const themeSetting = createSetting(defaultKv, THEME_KEY, parseTheme)
export const localeSetting = createSetting<Locale>(defaultKv, LOCALE_KEY, (raw) => toLocale(raw ?? undefined))

/** <html data-theme>를 지금 설정값으로 맞춘다. 시스템 변경·다른 탭 변경은 부트 스크립트가 따라간다 */
export function applyTheme(pref: ThemePreference = themeSetting.get()) {
  if (typeof document === 'undefined') return
  document.documentElement.dataset.theme = resolveTheme(pref, matchMedia('(prefers-color-scheme: light)').matches)
}

export function setThemePreference(pref: ThemePreference): KvResult<void> {
  const r = themeSetting.set(pref)
  applyTheme()
  return r
}

/** 데이터 초기화·백업 복원 뒤 호출 — 화면과 data-theme를 저장값으로 다시 맞춘다 */
export function reloadSettings() {
  themeSetting.notify()
  localeSetting.notify()
  applyTheme()
}

const serverTheme = (): ThemePreference => 'dark'

export function useThemePreference() {
  const preference = useSyncExternalStore(themeSetting.subscribe, themeSetting.get, serverTheme)
  return { preference, setPreference: setThemePreference }
}

/** 같은 화면의 다른 로케일 경로(/x ↔ /en/x, 검색·해시 유지) — navigate()·buildLocation()에 그대로 넘긴다 */
export const localeSwitch = (next: Locale) =>
  ({ to: '.', params: (prev: { locale?: string }) => ({ ...prev, locale: localeParam(next) }), search: true, hash: true, replace: true }) as const

/**
 * 언어 바꾸기 — locale:v1에 저장하고 경로를 옮긴다.
 * 로케일은 경로가 이긴다: 저장값으로 자동 리다이렉트하지 않는다. 지금 로케일은 app/nav의 useLocale()로 읽는다.
 */
export function useSetLocale() {
  const navigate = useNavigate()
  return (next: Locale) => {
    localeSetting.set(next)
    return navigate(localeSwitch(next))
  }
}
