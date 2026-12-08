import { describe, expect, it } from 'vitest'
import { hashToken, newToken, shouldTouch, TOUCH_EVERY_MS } from './token'

describe('세션 토큰', () => {
  it('43자 base64url, 매번 다르다', () => {
    const a = newToken()
    expect(a).toMatch(/^[A-Za-z0-9_-]{43}$/)
    expect(newToken()).not.toBe(a)
  })

  it('해시는 같은 입력이면 같고, pepper가 다르면 다르다', () => {
    expect(hashToken('t', 'p1')).toBe(hashToken('t', 'p1'))
    expect(hashToken('t', 'p1')).not.toBe(hashToken('t', 'p2'))
    expect(hashToken('t', 'p1')).toMatch(/^[0-9a-f]{64}$/)
  })

  it('하루가 지나야 연장한다', () => {
    const t = new Date('2026-12-09T00:00:00Z')
    expect(shouldTouch(t, t)).toBe(false)
    expect(shouldTouch(t, new Date(t.getTime() + TOUCH_EVERY_MS - 1))).toBe(false)
    expect(shouldTouch(t, new Date(t.getTime() + TOUCH_EVERY_MS))).toBe(true)
  })
})
