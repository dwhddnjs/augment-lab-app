import { describe, expect, it } from 'vitest'
import { challengeOf, isChallenge, resolveReturn, sameString } from './pkce'

const WEB = 'https://augmentlab.pages.dev'

describe('PKCE', () => {
  it('RFC 7636 부록 B 예시', () => {
    expect(challengeOf('dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk')).toBe('E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM')
  })
  it('challenge는 base64url 43자만', () => {
    expect(isChallenge(challengeOf('x'))).toBe(true)
    expect(isChallenge('a'.repeat(42))).toBe(false)
    expect(isChallenge('a'.repeat(44))).toBe(false)
    expect(isChallenge(`${'a'.repeat(42)}=`)).toBe(false)
    expect(isChallenge(`${'a'.repeat(42)}+`)).toBe(false)
  })
  it('상수 시간 비교', () => {
    expect(sameString('abc', 'abc')).toBe(true)
    expect(sameString('abc', 'abd')).toBe(false)
    expect(sameString('abc', 'abcd')).toBe(false)
  })
})

describe('웹 return', () => {
  it('같은 사이트 경로', () => {
    expect(resolveReturn('/en/mypage', WEB, false)).toBe(`${WEB}/en/mypage`)
    expect(resolveReturn('/', WEB, false)).toBe(`${WEB}/`)
    expect(resolveReturn('/mypage?x=1', WEB, false)).toBe(`${WEB}/mypage?x=1`)
  })
  it('다른 사이트·이상한 경로는 거부', () => {
    for (const r of ['https://evil.com/', '//evil.com/', '/\\evil.com', 'mypage', '/a#b', '/a b', '', `/${'a'.repeat(512)}`])
      expect(resolveReturn(r, WEB, true), r).toBeNull()
  })
  it('localhost 절대 주소는 개발 환경에서만', () => {
    expect(resolveReturn('http://localhost:5190/en/mypage', WEB, true)).toBe('http://localhost:5190/en/mypage')
    expect(resolveReturn('http://localhost:5190/en/mypage', WEB, false)).toBeNull()
    for (const r of ['http://localhost/', 'https://localhost:5190/', 'http://localhost:5190@evil.com/', 'http://localhost.evil.com:80/'])
      expect(resolveReturn(r, WEB, true), r).toBeNull()
  })
})
