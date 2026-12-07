import { describe, expect, it } from 'vitest'
import { parseTheme, resolveTheme } from '../../core/settings/theme.ts'
import { createKv } from '../kv.ts'
import { createSetting } from './settings.ts'

function memory() {
  const m = new Map<string, string>()
  return {
    m,
    getItem: (k: string) => m.get(k) ?? null,
    setItem: (k: string, v: string) => void m.set(k, v),
    removeItem: (k: string) => void m.delete(k),
  }
}

describe('설정', () => {
  it('theme:v1 — 기본 dark, 모르는 값도 dark', () => {
    expect(parseTheme(null)).toBe('dark')
    expect(parseTheme('weird')).toBe('dark')
    expect(parseTheme('system')).toBe('system')
    expect(resolveTheme('system', true)).toBe('light')
    expect(resolveTheme('system', false)).toBe('dark')
    expect(resolveTheme('light', false)).toBe('light')
  })

  it('저장·알림, 앱과 같은 문자열로 쓴다', () => {
    const s = memory()
    const theme = createSetting(createKv(() => s), 'theme:v1', parseTheme)
    let calls = 0
    const off = theme.subscribe(() => calls++)
    expect(theme.get()).toBe('dark')
    theme.set('light')
    expect(s.m.get('theme:v1')).toBe('light')
    expect(theme.get()).toBe('light')
    expect(calls).toBe(1)
    off()
    theme.set('system')
    expect(calls).toBe(1)
  })

  it('읽기 오류면 마지막 값을 유지한다', () => {
    const s = memory()
    let broken = false
    const kv = createKv(() => {
      if (broken) throw new Error('denied')
      return s
    })
    const theme = createSetting(kv, 'theme:v1', parseTheme)
    theme.set('system')
    expect(theme.get()).toBe('system')
    broken = true
    expect(theme.get()).toBe('system')
  })

  it('쓰기 실패는 결과로 돌려주고 저장된 값이 남는다', () => {
    const s = { ...memory(), setItem: () => { throw new DOMException('full', 'QuotaExceededError') } }
    const theme = createSetting(createKv(() => s), 'theme:v1', parseTheme)
    expect(theme.set('light').ok).toBe(false)
    expect(theme.get()).toBe('dark')
  })
})
