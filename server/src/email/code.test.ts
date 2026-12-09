import { describe, expect, it } from 'vitest'
import { codeHmac, emailTag, kstDay, Limiter, mailText, newCode, sameHmac } from './code'

const MIN = 60_000
const HOUR = 60 * MIN

describe('코드', () => {
  it('6자리 숫자(앞자리 0 포함), 고르게 나온다', () => {
    const codes = Array.from({ length: 5000 }, newCode)
    expect(codes.every((c) => /^\d{6}$/.test(c))).toBe(true)
    expect(codes.some((c) => c.startsWith('0'))).toBe(true)
    expect(new Set(codes).size).toBeGreaterThan(4900)
  })

  it('HMAC은 pepper·이메일·코드가 같을 때만 같다', () => {
    const h = codeHmac('p', 'a@b.com', '012345')
    expect(h).toMatch(/^[0-9a-f]{64}$/)
    expect(codeHmac('p', 'a@b.com', '012345')).toBe(h)
    expect(codeHmac('q', 'a@b.com', '012345')).not.toBe(h)
    expect(codeHmac('p', 'c@b.com', '012345')).not.toBe(h)
    expect(codeHmac('p', 'a@b.com', '012346')).not.toBe(h)
  })

  it('sameHmac — 같으면 참, 다르거나 길이가 다르면 거짓', () => {
    expect(sameHmac('abcd', 'abcd')).toBe(true)
    expect(sameHmac('abcd', 'abce')).toBe(false)
    expect(sameHmac('abcd', 'abc')).toBe(false)
  })

  it('emailTag는 8자이고 원문이 안 보인다', () => {
    expect(emailTag('a@b.com')).toMatch(/^[0-9a-f]{8}$/)
  })

  it('KST 날짜 — UTC 15:00에 바뀐다', () => {
    expect(kstDay(new Date('2026-12-09T14:59:59Z'))).toBe('2026-12-09')
    expect(kstDay(new Date('2026-12-09T15:00:00Z'))).toBe('2026-12-10')
  })

  it('메일 문구 — 제목에 코드, ko·en', () => {
    expect(mailText('ko', '012345').subject).toBe('증강연구소 로그인 코드 012345')
    expect(mailText('en', '012345').subject).toBe('Augment Lab sign-in code 012345')
    expect(mailText('ko', '012345').text).toContain('10분')
    expect(mailText('en', '012345').text).toContain('10 minutes')
  })
})

describe('Limiter', () => {
  it('60초 1회 + 시간당 5회', () => {
    const l = new Limiter([
      [MIN, 1],
      [HOUR, 5],
    ])
    let now = 0
    expect(l.take('a', now)).toBe(0)
    expect(l.take('a', now + 1000)).toBe(59) // 60초 창
    expect(l.take('b', now + 1000)).toBe(0) // 다른 키는 따로
    for (let i = 1; i < 5; i++) expect(l.take('a', (now += MIN))).toBe(0)
    now += MIN
    expect(l.take('a', now)).toBe(HOUR / 1000 - 5 * 60) // 첫 기록이 한 시간 지나야
    expect(l.take('a', HOUR - 1)).toBe(1) // 첫 기록이 빠지기 1ms 전
    expect(l.take('a', HOUR)).toBe(0) // 첫 기록(0ms)이 창에서 빠진 순간
  })

  it('막힌 시도는 기록하지 않는다', () => {
    const l = new Limiter([[MIN, 1]])
    expect(l.take('a', 0)).toBe(0)
    for (let t = 1000; t < MIN; t += 1000) expect(l.take('a', t)).toBeGreaterThan(0)
    expect(l.take('a', MIN + 1)).toBe(0)
  })
})
