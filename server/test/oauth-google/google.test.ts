// S-04: 구글 로그인 — 서버 경유 PKCE·ticket (spec/auth.md §3). 구글은 로컬 키로 서명한 가짜 id_token으로 흉내 낸다
import { randomBytes } from 'node:crypto'
import { exportJWK, generateKeyPair, SignJWT } from 'jose'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { GOOGLE_JWKS_URL, GOOGLE_TOKEN_URL, GoogleService } from '../../src/oauth/google/google.service'
import { challengeOf } from '../../src/oauth/google/pkce'
import { createTestApp, resetDb, type TestApp } from '../helpers/app'

const CLIENT_ID = 'test-client.apps.googleusercontent.com'
const GOOGLE_ENV = { GOOGLE_CLIENT_ID: CLIENT_ID, GOOGLE_CLIENT_SECRET: 'test-secret' }
type Claims = Record<string, unknown>

describe('구글 로그인', () => {
  let t: TestApp
  let claims: Claims
  /** 구글 토큰 엔드포인트가 받은 code_verifier — 서버 PKCE 확인용 */
  let lastCodeVerifier: string | null

  beforeAll(async () => {
    t = await createTestApp({ env: GOOGLE_ENV })
    const { publicKey, privateKey } = await generateKeyPair('RS256')
    const jwk = { ...(await exportJWK(publicKey)), kid: 'k1', alg: 'RS256', use: 'sig' }
    const sign = (c: Claims) => {
      const now = Math.floor(t.clock.now().getTime() / 1000)
      return new SignJWT({ iat: now, exp: now + 3600, ...c }).setProtectedHeader({ alg: 'RS256', kid: 'k1' }).sign(privateKey)
    }
    t.app.get(GoogleService).fetch = async (input, init) => {
      const url = String(input)
      if (url === GOOGLE_JWKS_URL) return Response.json({ keys: [jwk] })
      if (url === GOOGLE_TOKEN_URL) {
        const body = new URLSearchParams(String(init?.body))
        if (body.get('code') !== 'good-code') return Response.json({ error: 'invalid_grant' }, { status: 400 })
        lastCodeVerifier = body.get('code_verifier')
        return Response.json({ id_token: await sign(claims) })
      }
      throw new Error(`예상 밖 요청 ${url}`)
    }
  })
  afterAll(() => t.close())
  beforeEach(async () => {
    await resetDb(t)
    claims = { iss: 'https://accounts.google.com', aud: CLIENT_ID, sub: 'g-1', email: 'A@Example.com', email_verified: true }
    lastCodeVerifier = null
  })

  const newVerifier = () => randomBytes(32).toString('base64url')

  /** start → (구글) → callback. 돌아간 주소를 준다 */
  async function login(platform: 'ios' | 'android' | 'web', verifier: string, opts: { ret?: string; code?: string; beforeCallback?: () => void } = {}) {
    const start = await t
      .http()
      .get('/v1/auth/google/start')
      .query({ platform, challenge: challengeOf(verifier), ...(opts.ret ? { return: opts.ret } : {}) })
      .expect(302)
    const google = new URL(start.headers.location!)
    expect(google.origin + google.pathname).toBe('https://accounts.google.com/o/oauth2/v2/auth')
    expect(Object.fromEntries(google.searchParams)).toMatchObject({
      client_id: CLIENT_ID,
      redirect_uri: 'http://localhost:4000/v1/auth/google/callback',
      response_type: 'code',
      scope: 'openid email',
      code_challenge_method: 'S256',
    })
    opts.beforeCallback?.()
    const cb = await t
      .http()
      .get('/v1/auth/google/callback')
      .query({ state: google.searchParams.get('state'), code: opts.code ?? 'good-code' })
      .expect(302)
    return { location: cb.headers.location!, googleChallenge: google.searchParams.get('code_challenge') }
  }
  const ticketOf = (location: string) => /[#?]ticket=([^&]+)/.exec(location)?.[1] ?? ''
  const redeem = (ticket: string, verifier: string) => t.http().post('/v1/auth/ticket').send({ ticket, verifier })

  it('웹: return으로 돌아가 #ticket → 세션, 서버 PKCE도 맞다', async () => {
    const v = newVerifier()
    const { location, googleChallenge } = await login('web', v, { ret: '/en/mypage' })
    expect(location).toMatch(/^https:\/\/augmentlab\.pages\.dev\/en\/mypage#ticket=[\w-]{43}$/)
    expect(challengeOf(lastCodeVerifier!)).toBe(googleChallenge)
    const r = await redeem(ticketOf(location), v).expect(200)
    expect(r.body.user.email).toBe('a@example.com')
    expect(r.body.token).toMatch(/^[\w-]{43}$/)
    const me = await t.http().get('/v1/me').set({ Authorization: `Bearer ${r.body.token}` }).expect(200)
    expect(me.body.providers).toEqual(['google'])
    expect(await t.db.session.findFirst({ select: { platform: true } })).toEqual({ platform: 'WEB' })
    expect(await t.db.authFlow.count()).toBe(0)
  })

  it('앱(iOS·Android): augmentlab://auth?ticket=, 같은 구글 계정 = 같은 사용자', async () => {
    const ids: string[] = []
    for (const platform of ['ios', 'android'] as const) {
      const v = newVerifier()
      const { location } = await login(platform, v)
      expect(location).toMatch(/^augmentlab:\/\/auth\?ticket=[\w-]{43}$/)
      ids.push((await redeem(ticketOf(location), v).expect(200)).body.user.id)
    }
    expect(ids[0]).toBe(ids[1])
    expect((await t.db.session.findMany({ select: { platform: true }, orderBy: { platform: 'asc' } })).map((s) => s.platform)).toEqual(['IOS', 'ANDROID'])
  })

  it('ticket은 1회용 — 재사용·verifier 불일치(그 뒤 맞는 verifier도)·만료는 invalid_ticket', async () => {
    const v = newVerifier()
    const first = ticketOf((await login('ios', v)).location)
    await redeem(first, v).expect(200)
    expect((await redeem(first, v).expect(400)).body).toEqual({ error: { code: 'invalid_ticket' } })

    const second = ticketOf((await login('ios', v)).location)
    await redeem(second, newVerifier()).expect(400)
    await redeem(second, v).expect(400)

    const third = ticketOf((await login('ios', v)).location)
    t.clock.advance(61_000)
    await redeem(third, v).expect(400)
    await redeem('없는-ticket', v).expect(400)
    expect(await t.db.session.count()).toBe(1)
  })

  it('흐름 10분 만료·구글 거절·code 실패는 error로 돌려보낸다', async () => {
    const v = newVerifier()
    expect((await login('web', v, { ret: '/mypage', beforeCallback: () => t.clock.advance(10 * 60_000) })).location).toBe(
      'https://augmentlab.pages.dev/mypage#error=expired',
    )
    expect((await login('android', v, { code: 'bad-code' })).location).toBe('augmentlab://auth?error=google_failed')

    const start = await t.http().get('/v1/auth/google/start').query({ platform: 'ios', challenge: challengeOf(v) }).expect(302)
    const state = new URL(start.headers.location!).searchParams.get('state')
    const cb = await t.http().get('/v1/auth/google/callback').query({ state, error: 'access_denied' }).expect(302)
    expect(cb.headers.location).toBe('augmentlab://auth?error=cancelled')
    // 실패한 흐름은 지워져 같은 state로 다시 못 온다
    await t.http().get('/v1/auth/google/callback').query({ state, code: 'good-code' }).expect(400)
    expect(await t.db.authFlow.count()).toBe(0)
  })

  it('id_token 검증 — aud·iss가 다르거나 만료면 google_failed', async () => {
    for (const bad of [{ aud: 'other-client' }, { iss: 'https://evil.example' }, { exp: Math.floor(Date.parse('2026-12-08T00:00:00Z') / 1000) }]) {
      claims = { ...claims, ...bad }
      expect((await login('ios', newVerifier())).location).toBe('augmentlab://auth?error=google_failed')
      claims = { iss: 'https://accounts.google.com', aud: CLIENT_ID, sub: 'g-1', email: 'a@example.com', email_verified: true }
    }
    expect(await t.db.user.count()).toBe(0)
  })

  it('email_verified가 true가 아니면 계정을 만들지 않는다', async () => {
    for (const email_verified of [false, 'true', undefined]) {
      claims = { ...claims, email_verified }
      expect((await login('web', newVerifier())).location).toBe('https://augmentlab.pages.dev/#error=email_unverified')
    }
    expect(await t.db.user.count()).toBe(0)
  })

  it('입력 거부 — challenge 모양, 웹 return 규칙, 모르는 state, ticket 본문', async () => {
    const c = challengeOf('x')
    const start = (q: Record<string, string>) => t.http().get('/v1/auth/google/start').query(q)
    await start({ platform: 'ios', challenge: 'short' }).expect(400)
    await start({ platform: 'desktop', challenge: c }).expect(400)
    for (const ret of ['https://evil.com/', '//evil.com/x', 'mypage']) await start({ platform: 'web', challenge: c, return: ret }).expect(400)
    // 개발·테스트 환경은 워크트리별 localhost dev 서버로 돌아갈 수 있다
    const dev = await start({ platform: 'web', challenge: c, return: 'http://localhost:5190/en/mypage' }).expect(302)
    expect(dev.headers.location).toContain('accounts.google.com')

    expect((await t.http().get('/v1/auth/google/callback').query({ state: 'nope', code: 'good-code' }).expect(400)).body).toEqual({
      error: { code: 'bad_request' },
    })
    await t.http().post('/v1/auth/ticket').send({ ticket: 'x', verifier: 'short' }).expect(400)
    await t.http().post('/v1/auth/ticket').send({}).expect(400)
  })

  it('구글 설정이 없으면 503 not_configured', async () => {
    const bare = await createTestApp()
    try {
      const r = await bare.http().get('/v1/auth/google/start').query({ platform: 'ios', challenge: challengeOf('x') }).expect(503)
      expect(r.body).toEqual({ error: { code: 'not_configured' } })
    } finally {
      await bare.close()
    }
  })
})
