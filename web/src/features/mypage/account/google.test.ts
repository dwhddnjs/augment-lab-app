import { expect, test } from 'vitest'
import { challengeOf, googleStartUrl, newVerifier, readAuthHash } from './google.ts'

test('verifier — 43자 base64url, 매번 다르다', () => {
  const a = newVerifier()
  expect(a).toMatch(/^[A-Za-z0-9_-]{43}$/)
  expect(newVerifier()).not.toBe(a)
})

test('challenge — RFC 7636 부록 B 예시', async () => {
  expect(await challengeOf('dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk')).toBe('E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM')
})

test('시작 주소 — platform=web, return은 인코딩', () => {
  const u = new URL(googleStartUrl('https://api.example', 'c'.repeat(43), '/en/mypage'))
  expect(u.origin + u.pathname).toBe('https://api.example/v1/auth/google/start')
  expect(Object.fromEntries(u.searchParams)).toEqual({ platform: 'web', challenge: 'c'.repeat(43), return: '/en/mypage' })
  expect(new URL(googleStartUrl('https://api.example', 'x', 'http://localhost:5190/mypage')).searchParams.get('return')).toBe('http://localhost:5190/mypage')
})

test('#ticket·#error 읽기', () => {
  expect(readAuthHash('#ticket=abc-_1')).toEqual({ ticket: 'abc-_1' })
  expect(readAuthHash('#error=email_unverified')).toEqual({ error: 'email_unverified' })
  expect(readAuthHash('')).toBeNull()
  expect(readAuthHash('#section')).toBeNull()
  expect(readAuthHash('#ticket=')).toBeNull()
})
