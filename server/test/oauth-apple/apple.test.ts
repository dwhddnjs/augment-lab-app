// S-05: 애플 로그인·탈퇴 때 토큰 취소 (spec/auth.md §4) — 애플 대신 로컬 키와 가짜 fetch
import { randomBytes } from 'node:crypto'
import { createLocalJWKSet, exportJWK, exportPKCS8, generateKeyPair, type JWTPayload, SignJWT } from 'jose'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { APPLE_ISSUER, open, sha256Hex } from '../../src/oauth/apple/apple-crypto'
import { AppleIo } from '../../src/oauth/apple/apple.service'
import { createTestApp, resetDb, signIn, type TestApp } from '../helpers/app'

const TOKEN_KEY = randomBytes(32).toString('base64')
const RAW = 'raw-nonce-1'
type Key = Awaited<ReturnType<typeof generateKeyPair>>['privateKey']

describe('애플 로그인', () => {
  let t: TestApp
  let sign: (claims: JWTPayload, key?: Key) => Promise<string>
  let otherKey: Key
  let calls: Array<{ url: string; body: URLSearchParams }>
  let reply: (path: string) => Response

  beforeAll(async () => {
    const es = await generateKeyPair('ES256', { extractable: true })
    t = await createTestApp({
      env: { APPLE_TEAM_ID: 'TEAM123', APPLE_KEY_ID: 'KEY456', APPLE_PRIVATE_KEY: (await exportPKCS8(es.privateKey)).replace(/\n/g, '\\n'), APPLE_TOKEN_KEY: TOKEN_KEY },
    })
    const rs = await generateKeyPair('RS256', { extractable: true })
    otherKey = (await generateKeyPair('RS256')).privateKey
    const io = t.app.get(AppleIo)
    io.jwks = createLocalJWKSet({ keys: [{ ...(await exportJWK(rs.publicKey)), kid: 'k1', alg: 'RS256' }] })
    io.fetch = async (url, init) => {
      calls.push({ url: String(url), body: init!.body as URLSearchParams })
      return reply(new URL(String(url)).pathname)
    }
    sign = (claims, key = rs.privateKey) => {
      const now = Math.floor(t.clock.now().getTime() / 1000)
      // 기본 클레임을 claims가 덮어쓴다(setIssuer 등은 덮어쓰기를 되돌리므로 안 쓴다)
      const base = { iss: APPLE_ISSUER, aud: 'com.augmentlab', sub: '001.apple-sub', iat: now, exp: now + 600, nonce: sha256Hex(RAW) }
      return new SignJWT({ ...base, ...claims }).setProtectedHeader({ alg: 'RS256', kid: 'k1' }).sign(key)
    }
  })
  afterAll(() => t.close())
  beforeEach(async () => {
    await resetDb(t)
    calls = []
    reply = () => Response.json({ refresh_token: 'rt-1', id_token: 'x' })
  })

  /** 서명한 토큰으로 로그인 → 기대 상태 코드 확인 */
  const login = async (claims: JWTPayload, status: number, rawNonce = RAW, key?: Key) => {
    const r = await t.http().post('/v1/auth/apple').send({ identityToken: await sign(claims, key), authorizationCode: 'code-1', rawNonce })
    expect(r.status).toBe(status)
    return r
  }
  const appleRow = () => t.db.identity.findFirstOrThrow({ where: { provider: 'APPLE' } })

  it('첫 로그인 — 세션, code 교환, refresh token은 암호화해 보관', async () => {
    const r = await login({ email: 'A@Example.com', email_verified: 'true' }, 200)
    expect(r.body.user.email).toBe('a@example.com')
    expect(calls).toHaveLength(1)
    expect(calls[0]!.url).toBe(`${APPLE_ISSUER}/auth/token`)
    expect(Object.fromEntries(calls[0]!.body)).toMatchObject({ client_id: 'com.augmentlab', code: 'code-1', grant_type: 'authorization_code' })
    expect(calls[0]!.body.get('client_secret')!.split('.')).toHaveLength(3)
    const row = await appleRow()
    expect(row.appleRefreshToken).not.toContain('rt-1')
    expect(open(TOKEN_KEY, row.appleRefreshToken!)).toBe('rt-1')
    const s = await t.db.session.findFirstOrThrow()
    expect(s.platform).toBe('IOS')
  })

  it('두 번째부터는 이메일 없이 subject로 같은 사용자, 교환은 다시 안 한다', async () => {
    const first = await login({ email: 'b@example.com', email_verified: true }, 200)
    const again = await login({}, 200)
    expect(again.body.user.id).toBe(first.body.user.id)
    expect(calls).toHaveLength(1)
  })

  it('같은 검증 이메일의 기존 사용자에 붙는다', async () => {
    const { userId } = await signIn(t, 'c@example.com')
    const r = await login({ email: 'c@example.com', email_verified: 'true' }, 200)
    expect(r.body.user.id).toBe(userId)
    const me = await t.http().get('/v1/me').set('Authorization', `Bearer ${r.body.token}`).expect(200)
    expect(me.body.providers).toEqual(['apple'])
  })

  it('거부 — nonce·aud·iss·만료·서명·이메일 없는 첫 로그인 → 400 invalid_token', async () => {
    const bad = { error: { code: 'invalid_token' } }
    const ok = { email: 'd@example.com', email_verified: 'true' }
    expect((await login(ok, 400, 'other-nonce')).body).toEqual(bad)
    expect((await login({ ...ok, aud: 'com.other' }, 400)).body).toEqual(bad)
    expect((await login({ ...ok, iss: 'https://evil.example' }, 400)).body).toEqual(bad)
    expect((await login({ ...ok, exp: Math.floor(t.clock.now().getTime() / 1000) - 1 }, 400)).body).toEqual(bad)
    expect((await login(ok, 400, RAW, otherKey)).body).toEqual(bad)
    expect((await login({}, 400)).body).toEqual(bad)
    expect(await t.db.user.count()).toBe(0)
    expect(calls).toHaveLength(0)
  })

  it('code 교환이 실패해도 로그인은 되고, 다음 로그인 때 다시 교환한다', async () => {
    reply = () => new Response('{"error":"invalid_grant"}', { status: 400 })
    await login({ email: 'e@example.com', email_verified: 'true' }, 200)
    expect((await appleRow()).appleRefreshToken).toBeNull()
    reply = () => Response.json({ refresh_token: 'rt-2' })
    await login({}, 200)
    expect(open(TOKEN_KEY, (await appleRow()).appleRefreshToken!)).toBe('rt-2')
  })

  it('탈퇴 — 애플에 refresh token 취소 요청 후 삭제, 취소가 실패해도 삭제', async () => {
    const r = await login({ email: 'f@example.com', email_verified: 'true' }, 200)
    calls = []
    await t.http().delete('/v1/me').set('Authorization', `Bearer ${r.body.token}`).expect(204)
    expect(calls).toHaveLength(1)
    expect(calls[0]!.url).toBe(`${APPLE_ISSUER}/auth/revoke`)
    expect(Object.fromEntries(calls[0]!.body)).toMatchObject({ client_id: 'com.augmentlab', token: 'rt-1', token_type_hint: 'refresh_token' })
    expect(await t.db.user.count()).toBe(0)

    const r2 = await login({ email: 'g@example.com', email_verified: 'true' }, 200)
    reply = () => new Response('', { status: 500 })
    await t.http().delete('/v1/me').set('Authorization', `Bearer ${r2.body.token}`).expect(204)
    expect(await t.db.user.count()).toBe(0)
  })

  it('애플 연결이 없는 사용자 탈퇴엔 애플을 부르지 않는다', async () => {
    const { token } = await signIn(t, 'h@example.com')
    await t.http().delete('/v1/me').set('Authorization', `Bearer ${token}`).expect(204)
    expect(calls).toHaveLength(0)
  })

  it('입력 거부', async () => {
    await t.http().post('/v1/auth/apple').send({}).expect(400)
    await t.http().post('/v1/auth/apple').send({ identityToken: 'x', authorizationCode: 'y' }).expect(400)
    expect((await t.http().post('/v1/auth/apple').send({ identityToken: 'not.a.jwt', authorizationCode: 'y', rawNonce: 'z' }).expect(400)).body).toEqual({
      error: { code: 'invalid_token' },
    })
  })
})

it('애플 키가 없는 서버 → 503 not_configured', async () => {
  const t = await createTestApp()
  try {
    const r = await t.http().post('/v1/auth/apple').send({ identityToken: 'a', authorizationCode: 'b', rawNonce: 'c' }).expect(503)
    expect(r.body).toEqual({ error: { code: 'not_configured' } })
  } finally {
    await t.close()
  }
})
