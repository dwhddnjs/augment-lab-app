// S-03: 이메일 코드 로그인 (spec/auth.md §2, api.md §1 이메일 코드)
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { EmailService, RateLimited } from '../../src/email/email.service'
import { createTestApp, resetDb, signIn, type TestApp } from '../helpers/app'

const MIN = 60_000

describe('이메일 코드', () => {
  let t: TestApp
  // 제한 카운터가 앱(프로세스) 메모리라 테스트마다 새 앱
  beforeEach(async () => {
    t = await createTestApp()
    await resetDb(t)
  })
  afterEach(() => t.close())

  const start = (email: string, locale = 'ko') => t.http().post('/v1/auth/email/start').send({ email, locale })
  const verify = (email: string, code: string, platform = 'ios') => t.http().post('/v1/auth/email/verify').send({ email, code, platform })
  const mailbox = async (email: string) => (await t.http().get('/test/mailbox').query({ email }).expect(200)).body as { subject: string; text: string; code: string }
  const wrong = (code: string) => String((Number(code) + 1) % 1_000_000).padStart(6, '0')

  it('정상 왕복 — 코드 메일(ko) → 세션, 이메일은 정규화, 코드는 한 번만', async () => {
    await start(' A@Example.com ').expect(204)
    const mail = await mailbox('a@example.com')
    expect(mail.subject).toBe(`증강연구소 로그인 코드 ${mail.code}`)
    expect(mail.text).toContain(mail.code)
    const r = await verify('a@example.com', mail.code).expect(200)
    expect(r.body.token).toMatch(/^[\w-]{43}$/)
    expect(r.body.user.email).toBe('a@example.com')
    const me = await t.http().get('/v1/me').set('Authorization', `Bearer ${r.body.token}`).expect(200)
    expect(me.body.providers).toEqual(['email'])
    expect((await verify('a@example.com', mail.code).expect(400)).body).toEqual({ error: { code: 'invalid_code' } })
    expect(await t.db.emailCode.count()).toBe(0)
  })

  it('영어 메일, 모르는 locale은 영어', async () => {
    await start('b@example.com', 'en').expect(204)
    expect((await mailbox('b@example.com')).subject).toMatch(/^Augment Lab sign-in code \d{6}$/)
    t.clock.advance(MIN)
    await start('b@example.com', 'ja').expect(204)
    expect((await mailbox('b@example.com')).subject).toMatch(/^Augment Lab sign-in code/)
  })

  it('이미 있는 사용자도 같은 204, 검증하면 그 사용자에 붙는다', async () => {
    const { userId } = await signIn(t, 'c@example.com')
    await start('c@example.com').expect(204)
    const r = await verify('C@example.com', (await mailbox('c@example.com')).code).expect(200)
    expect(r.body.user.id).toBe(userId)
  })

  it('10분이 지나면 만료', async () => {
    await start('d@example.com').expect(204)
    const { code } = await mailbox('d@example.com')
    t.clock.advance(10 * MIN)
    await verify('d@example.com', code).expect(400)
    expect(await t.db.emailCode.count()).toBe(0)
  })

  it('만료된 남의 코드는 다음 발송 때 지워진다(가입 안 한 이메일을 남기지 않는다)', async () => {
    await start('stale@example.com').expect(204)
    t.clock.advance(10 * MIN + 1)
    await start('fresh@example.com').expect(204)
    expect((await t.db.emailCode.findMany({ select: { email: true } })).map((r) => r.email)).toEqual(['fresh@example.com'])
  })

  it('4번 틀려도 맞히면 통과, 5번 틀리면 코드가 지워진다', async () => {
    await start('e@example.com').expect(204)
    const e = await mailbox('e@example.com')
    for (let i = 0; i < 4; i++) await verify('e@example.com', wrong(e.code)).expect(400)
    await verify('e@example.com', e.code).expect(200)

    t.clock.advance(MIN)
    await start('e@example.com').expect(204)
    const f = await mailbox('e@example.com')
    for (let i = 0; i < 5; i++) await verify('e@example.com', wrong(f.code)).expect(400)
    expect(await t.db.emailCode.count()).toBe(0)
    await verify('e@example.com', f.code).expect(400)
  })

  it('다시 보내기는 60초 뒤, 새 코드만 유효', async () => {
    await start('f@example.com').expect(204)
    const first = await mailbox('f@example.com')
    const r = await start('f@example.com').expect(429)
    expect(r.body).toEqual({ error: { code: 'rate_limited' } })
    expect(r.headers['retry-after']).toBe('60')
    t.clock.advance(MIN)
    await start('f@example.com').expect(204)
    const second = await mailbox('f@example.com')
    if (second.code !== first.code) await verify('f@example.com', first.code).expect(400)
    await verify('f@example.com', second.code).expect(200)
  })

  it('같은 이메일 시간당 5통', async () => {
    for (let i = 0; i < 5; i++) {
      await start('g@example.com').expect(204)
      t.clock.advance(MIN)
    }
    const r = await start('g@example.com').expect(429)
    expect(r.headers['retry-after']).toBe(String(60 * 60 - 5 * 60))
    t.clock.advance(55 * MIN)
    await start('g@example.com').expect(204)
  })

  it('하루 400통 → 503 daily_mail_limit, KST 자정에 풀린다', async () => {
    // 시계는 2026-12-09 09:00 KST
    for (let i = 0; i < 400; i++) await start(`u${i}@example.com`).expect(204)
    expect((await start('late@example.com').expect(503)).body).toEqual({ error: { code: 'daily_mail_limit' } })
    t.clock.advance(15 * 60 * MIN - 1) // 23:59:59.999 KST
    await start('late@example.com').expect(503)
    t.clock.advance(1)
    await start('late@example.com').expect(204)
  }, 60_000)

  it('IP 시간당 20통(RATE_LIMIT=on일 때)', async () => {
    await t.close()
    t = await createTestApp({ env: { RATE_LIMIT: 'on' } })
    const service = t.app.get(EmailService)
    for (let i = 0; i < 20; i++) await service.start(`ip${i}@example.com`, 'en', '203.0.113.7')
    const err = await service.start('ip20@example.com', 'en', '203.0.113.7').catch((e: unknown) => e)
    expect(err).toBeInstanceOf(RateLimited)
    expect((err as RateLimited).retryAfter).toBe(3600)
    await service.start('ip20@example.com', 'en', '198.51.100.1') // 다른 IP는 따로
  })

  it('입력 거부', async () => {
    await start('not-an-email').expect(400)
    await start('a'.repeat(250) + '@b.com').expect(400)
    await t.http().post('/v1/auth/email/start').send({}).expect(400)
    await verify('a@example.com', '12345').expect(400)
    await verify('a@example.com', '12345a').expect(400)
    await verify('a@example.com', '123456', 'mac').expect(400)
    expect((await verify('nobody@example.com', '123456').expect(400)).body).toEqual({ error: { code: 'invalid_code' } })
    await t.http().get('/test/mailbox').query({ email: 'nobody@example.com' }).expect(404)
  })

  it('운영 설정 — SMTP가 없으면 503 not_configured, 테스트 메일함 라우트 없음', async () => {
    const prod = await createTestApp({ env: { NODE_ENV: 'production' } })
    try {
      expect((await prod.http().post('/v1/auth/email/start').send({ email: 'a@example.com', locale: 'ko' }).expect(503)).body).toEqual({
        error: { code: 'not_configured' },
      })
      await prod.http().get('/test/mailbox').query({ email: 'a@example.com' }).expect(404)
    } finally {
      await prod.close()
    }
  })
})
