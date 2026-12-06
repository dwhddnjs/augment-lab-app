import { describe, expect, it } from 'vitest'
import { bootScript } from './boot-script.ts'

function run(stored: string | null, systemLight: boolean) {
  const env = {
    store: stored,
    light: systemLight,
    root: { dataset: {} as Record<string, string> },
    onMedia: undefined as undefined | (() => void),
    onStorage: undefined as undefined | ((e: { key: string | null }) => void),
  }
  const media = { get matches() { return env.light }, addEventListener: (_: string, f: () => void) => { env.onMedia = f } }
  new Function('document', 'matchMedia', 'localStorage', 'addEventListener', bootScript)(
    { documentElement: env.root },
    () => media,
    { getItem: () => env.store },
    (_: string, f: (e: { key: string | null }) => void) => { env.onStorage = f },
  )
  return env
}

describe('부트 스크립트', () => {
  it('저장값 → data-theme, 없으면 dark', () => {
    expect(run(null, true).root.dataset.theme).toBe('dark')
    expect(run('light', false).root.dataset.theme).toBe('light')
    expect(run('dark', true).root.dataset.theme).toBe('dark')
    expect(run('system', true).root.dataset.theme).toBe('light')
    expect(run('system', false).root.dataset.theme).toBe('dark')
  })

  it('system이면 OS 변경을 따라간다', () => {
    const env = run('system', false)
    env.light = true
    env.onMedia?.()
    expect(env.root.dataset.theme).toBe('light')
  })

  it('다른 탭이 theme:v1을 바꾸면 다시 맞춘다', () => {
    const env = run('dark', false)
    env.store = 'light'
    env.onStorage?.({ key: 'builds:v1' })
    expect(env.root.dataset.theme).toBe('dark')
    env.onStorage?.({ key: 'theme:v1' })
    expect(env.root.dataset.theme).toBe('light')
  })

  it('저장소 접근이 막혀도 던지지 않고 dark', () => {
    const root = { dataset: {} as Record<string, string> }
    new Function('document', 'matchMedia', 'localStorage', 'addEventListener', bootScript)(
      { documentElement: root },
      () => ({ matches: true, addEventListener() {} }),
      { getItem() { throw new Error('denied') } },
      () => {},
    )
    expect(root.dataset.theme).toBe('dark')
  })
})
