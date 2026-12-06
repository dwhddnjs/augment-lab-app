import { describe, expect, it } from 'vitest'
import { gameData, loadGameData } from './load.ts'
import { localeParam, toLocale } from './locale.ts'

describe('로케일', () => {
  it('en만 영어, 나머지는 한국어', () => {
    expect(toLocale('en')).toBe('en')
    expect(toLocale(undefined)).toBe('ko')
    expect(toLocale('ko')).toBe('ko')
    expect(localeParam('ko')).toBeUndefined()
    expect(localeParam('en')).toBe('en')
  })
})

describe('loadGameData', () => {
  it('불러오기 전 동기 읽기는 던진다', () => {
    expect(() => gameData('en')).toThrow()
  })
  it('로케일 청크와 공용 데이터를 합친다', async () => {
    const ko = await loadGameData('ko')
    expect(gameData('ko')).toBe(ko)
    expect(ko.locale).toBe('ko')
    expect(ko.version.patch).toMatch(/^\d+\.\d+$/)
    expect(Array.isArray(ko.augments)).toBe(true)
    expect(await loadGameData('ko')).toBe(ko)
  })
})
