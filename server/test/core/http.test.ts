// S-01 바닥: 상태 확인·오류 형식·인증 가드·세션 만료/연장·CORS·본문 한도·속도 제한·테스트 전용 라우트
// 모듈(계정·동기화 등)이 채워져도 깨지지 않게 실제 경로 대신 이 파일의 시험용 경로(/probe, /v1/auth/probe)를 쓴다
import { Body, Controller, Get, Post, UseGuards } from '@nestjs/common'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { SessionGuard, SessionId, UserId } from '../../src/session/session.guard'
import { SESSION_TTL_MS } from '../../src/session/token'
import { createTestApp, resetDb, signIn, type TestApp } from '../helpers/app'

@Controller('probe')
@UseGuards(SessionGuard)
class GuardedProbe {
  @Get()
  who(@UserId() userId: string, @SessionId() sessionId: string) {
    return { userId, sessionId }
  }

  @Post()
  echo(@Body() body: unknown) {
    return body
  }
}

@Controller('v1/auth/probe')
class AuthProbe {
  @Post()
  ok() {
    return { ok: true }
  }
}

const controllers = [GuardedProbe, AuthProbe]

const HOUR = 60 * 60 * 1000
const WEB = 'https://augmentlab.pages.dev'

describe('HTTP 바닥', () => {
  let t: TestApp
  beforeAll(async () => {
    t = await createTestApp({ controllers })
  })
  afterAll(() => t.close())
  beforeEach(() => resetDb(t))

  it('GET /healthz → 200 {ok:true}', async () => {
    const r = await t.http().get('/healthz').expect(200)
    expect(r.body).toEqual({ ok: true })
  })

  it('모르는 경로 → 404 not_found', async () => {
    const r = await t.http().get('/nope').expect(404)
    expect(r.body).toEqual({ error: { code: 'not_found' } })
  })

  describe('인증 가드', () => {
    it('토큰이 없거나 모양이 틀리거나 모르는 토큰이면 401 unauthorized', async () => {
      for (const auth of [undefined, 'Bearer', 'Bearer short', `Basic ${'a'.repeat(43)}`, `Bearer ${'a'.repeat(43)}`]) {
        const req = t.http().get('/probe')
        const r = await (auth ? req.set('Authorization', auth) : req)
        expect([auth, r.status, r.body]).toEqual([auth, 401, { error: { code: 'unauthorized' } }])
      }
    })

    it('Bearer가 필요한 실제 경로 전부 가드가 있다', async () => {
      for (const [m, p] of [
        ['post', '/v1/sync'],
        ['post', '/v1/auth/logout'],
        ['get', '/v1/me'],
        ['delete', '/v1/me'],
      ] as const) {
        expect([p, (await t.http()[m](p)).status]).toEqual([p, 401])
      }
    })

    it('살아 있는 세션은 통과하고 @UserId·@SessionId가 채워진다', async () => {
      const { token, userId } = await signIn(t)
      const r = await t.http().get('/probe').set('Authorization', `Bearer ${token}`).expect(200)
      const s = await t.db.session.findFirstOrThrow({ where: { userId } })
      expect(r.body).toEqual({ userId, sessionId: s.id })
    })

    it('90일 지나면 401이고 세션 행이 지워진다', async () => {
      const { token, userId } = await signIn(t)
      t.clock.advance(SESSION_TTL_MS)
      await t.http().get('/probe').set('Authorization', `Bearer ${token}`).expect(401)
      expect(await t.db.session.count({ where: { userId } })).toBe(0)
    })

    it('쓸 때마다 연장하되 하루 한 번만 쓴다', async () => {
      const { token, userId } = await signIn(t)
      const first = await t.db.session.findFirstOrThrow({ where: { userId } })

      t.clock.advance(12 * HOUR)
      await t.http().get('/probe').set('Authorization', `Bearer ${token}`).expect(200)
      expect((await t.db.session.findFirstOrThrow({ where: { userId } })).expiresAt).toEqual(first.expiresAt)

      t.clock.advance(13 * HOUR)
      await t.http().get('/probe').set('Authorization', `Bearer ${token}`).expect(200)
      const s = await t.db.session.findFirstOrThrow({ where: { userId } })
      expect(s.lastUsedAt).toEqual(t.clock.now())
      expect(s.expiresAt.getTime()).toBe(t.clock.now().getTime() + SESSION_TTL_MS)

      // 연장됐으니 처음 기준 90일이 지나도 살아 있다
      t.clock.advance(SESSION_TTL_MS - 25 * HOUR + HOUR)
      await t.http().get('/probe').set('Authorization', `Bearer ${token}`).expect(200)
    })
  })

  describe('CORS', () => {
    it('웹 주소 사전 요청은 허용', async () => {
      const r = await t
        .http()
        .options('/probe')
        .set('Origin', WEB)
        .set('Access-Control-Request-Method', 'POST')
        .set('Access-Control-Request-Headers', 'authorization,content-type')
      expect(r.status).toBe(204)
      expect(r.headers['access-control-allow-origin']).toBe(WEB)
      expect(r.headers['access-control-allow-headers']).toBe('Authorization,Content-Type')
      expect(r.headers['access-control-allow-credentials']).toBeUndefined()
    })

    it('오류 응답에도 CORS 헤더가 붙어 웹이 코드를 읽는다', async () => {
      const r = await t.http().get('/probe').set('Origin', WEB).expect(401)
      expect(r.headers['access-control-allow-origin']).toBe(WEB)
    })

    it('모르는 주소는 허용 헤더가 없다', async () => {
      const r = await t.http().options('/probe').set('Origin', 'https://evil.example').set('Access-Control-Request-Method', 'POST')
      expect(r.headers['access-control-allow-origin']).toBeUndefined()
    })
  })

  describe('본문', () => {
    it('1MB 넘으면 413 too_large', async () => {
      const big = JSON.stringify({ puts: ['x'.repeat(1024 * 1024)] })
      const r = await t.http().post('/probe').set('Content-Type', 'application/json').send(big)
      expect([r.status, r.body]).toEqual([413, { error: { code: 'too_large' } }])
    })

    it('깨진 JSON은 400 bad_request', async () => {
      const r = await t.http().post('/probe').set('Content-Type', 'application/json').send('{"a":')
      expect([r.status, r.body]).toEqual([400, { error: { code: 'bad_request' } }])
    })
  })
})

describe('속도 제한(IP 기준)', () => {
  let t: TestApp
  beforeAll(async () => {
    t = await createTestApp({ env: { RATE_LIMIT: 'on' }, controllers })
  })
  afterAll(() => t.close())

  it('전역 60회/분 → 61번째 429 + Retry-After, 다른 IP는 따로 센다', async () => {
    const ip = (n: string) => ({ 'X-Forwarded-For': n })
    for (let i = 0; i < 60; i++) await t.http().get('/healthz').set(ip('10.0.0.1')).expect(200)
    const r = await t.http().get('/healthz').set(ip('10.0.0.1'))
    expect([r.status, r.body]).toEqual([429, { error: { code: 'rate_limited' } }])
    expect(Number(r.headers['retry-after'])).toBeGreaterThan(0)
    await t.http().get('/healthz').set(ip('10.0.0.2')).expect(200)
  })

  it('/v1/auth/* 20회/분', async () => {
    const h = { 'X-Forwarded-For': '10.0.0.3' }
    for (let i = 0; i < 20; i++) await t.http().post('/v1/auth/probe').set(h).expect(201)
    const r = await t.http().post('/v1/auth/probe').set(h)
    expect([r.status, r.body]).toEqual([429, { error: { code: 'rate_limited' } }])
    expect(Number(r.headers['retry-after'])).toBeGreaterThan(0)
    await t.http().get('/healthz').set(h).expect(200) // 인증 밖 경로는 전역 제한만
  })
})

describe('운영 설정', () => {
  it('테스트 메일함 라우트가 없다', async () => {
    const t = await createTestApp({ env: { NODE_ENV: 'production' } })
    try {
      await t.http().get('/test/mailbox').expect(404)
      const r = await t.http().options('/probe').set('Origin', 'http://localhost:5190').set('Access-Control-Request-Method', 'POST')
      expect(r.headers['access-control-allow-origin']).toBeUndefined()
    } finally {
      await t.close()
    }
  })
})
