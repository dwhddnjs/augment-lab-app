import { describe, expect, it } from 'vitest'
import { L10n } from './l10n.ts'

const L = L10n({ ko: { title: '홈' }, en: { title: 'Home', back: 'Back' } })

describe('L10n', () => {
  it('로케일 사전에서 꺼낸다', () => {
    expect(L.t('ko')('title')).toBe('홈')
    expect(L.t('en')('title')).toBe('Home')
  })

  it('ko에 없는 키는 en으로 폴백', () => {
    expect(L.t('ko')('back')).toBe('Back')
  })

  it('어디에도 없는 키는 빈 문자열', () => {
    expect(L.t('ko')('nope' as 'title')).toBe('')
  })

  it('타입: en에 없는 키는 ko에도 쓸 수 없고, 없는 키로 꺼낼 수 없다', () => {
    // @ts-expect-error en에 없는 키
    L10n({ ko: { extra: 'x' }, en: { title: 'Home' } })
    // @ts-expect-error 없는 키
    L.t('en')('nope')
  })
})
