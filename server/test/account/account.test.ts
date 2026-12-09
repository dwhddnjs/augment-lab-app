// S-02: 계정 연결 규칙·/v1/me·로그아웃·탈퇴 (spec/auth.md §5·§6)
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { AccountService } from '../../src/account/account.service'
import { SessionService } from '../../src/session/session.service'
import { createTestApp, resetDb, signIn, type TestApp } from '../helpers/app'

describe('계정', () => {
  let t: TestApp
  let accounts: AccountService
  beforeAll(async () => {
    t = await createTestApp()
    accounts = t.app.get(AccountService)
  })
  afterAll(() => t.close())
  beforeEach(() => resetDb(t))

  const bearer = (token: string) => ({ Authorization: `Bearer ${token}` })
  const sessionFor = async (userId: string, platform: 'ios' | 'web' = 'ios') =>
    (await t.app.get(SessionService).issueSession(userId, platform)).token

  describe('findOrCreateUser', () => {
    it('처음이면 사용자 + identity를 만들고, 같은 (provider, subject)면 같은 사용자', async () => {
      const a = await accounts.findOrCreateUser({ provider: 'GOOGLE', subject: 'g-1', email: 'A@Example.com ', emailVerified: true })
      const b = await accounts.findOrCreateUser({ provider: 'GOOGLE', subject: 'g-1', email: 'a@example.com', emailVerified: true })
      expect(b).toBe(a)
      const u = await t.db.user.findUniqueOrThrow({ where: { id: a }, include: { identities: true } })
      expect(u.email).toBe('a@example.com')
      expect(u.identities.map((i) => [i.provider, i.subject, i.email])).toEqual([['GOOGLE', 'g-1', 'a@example.com']])
    })

    it('같은 검증 이메일이면 다른 로그인 수단도 같은 사용자에 붙는다', async () => {
      const g = await accounts.findOrCreateUser({ provider: 'GOOGLE', subject: 'g-1', email: 'a@example.com', emailVerified: true })
      const e = await accounts.findOrCreateUser({ provider: 'EMAIL', subject: 'a@example.com', email: 'A@EXAMPLE.COM', emailVerified: true })
      expect(e).toBe(g)
      const r = await t.http().get('/v1/me').set(bearer(await sessionFor(g))).expect(200)
      expect(r.body).toEqual({ id: g, email: 'a@example.com', providers: ['google', 'email'] })
    })

    it('애플처럼 이메일 없이 와도 identity가 있으면 그 사용자', async () => {
      const a = await accounts.findOrCreateUser({ provider: 'APPLE', subject: 'ap-1', email: 'x@privaterelay.appleid.com', emailVerified: true })
      expect(await accounts.findOrCreateUser({ provider: 'APPLE', subject: 'ap-1', email: null, emailVerified: false })).toBe(a)
    })

    it('미검증·없는 이메일은 연결도 생성도 안 한다 → 409 email_unverified', async () => {
      const g = await accounts.findOrCreateUser({ provider: 'GOOGLE', subject: 'g-1', email: 'a@example.com', emailVerified: true })
      for (const email of ['a@example.com', 'new@example.com', null]) {
        await expect(accounts.findOrCreateUser({ provider: 'GOOGLE', subject: 'g-2', email, emailVerified: email === null })).rejects.toMatchObject({
          status: 409,
          code: 'email_unverified',
        })
      }
      expect(await t.db.user.count()).toBe(1)
      expect(await t.db.identity.count({ where: { userId: g } })).toBe(1)
    })

    it('같은 이메일로 동시에 두 번 가입해도 사용자는 하나', async () => {
      const ids = await Promise.all([
        accounts.findOrCreateUser({ provider: 'EMAIL', subject: 'c@example.com', email: 'c@example.com', emailVerified: true }),
        accounts.findOrCreateUser({ provider: 'GOOGLE', subject: 'g-c', email: 'c@example.com', emailVerified: true }),
        accounts.findOrCreateUser({ provider: 'EMAIL', subject: 'c@example.com', email: 'c@example.com', emailVerified: true }),
      ])
      expect(new Set(ids).size).toBe(1)
      expect(await t.db.user.count()).toBe(1)
      expect(await t.db.identity.count()).toBe(2)
    })
  })

  describe('GET /v1/me', () => {
    it('토큰 없으면 401', async () => {
      await t.http().get('/v1/me').expect(401)
    })
  })

  describe('POST /v1/auth/logout', () => {
    it('이 세션만 지운다 — 그 토큰은 401, 같은 사람의 다른 기기는 그대로', async () => {
      const web = await signIn(t, 'a@example.com', 'web')
      const phone = await sessionFor(web.userId, 'ios')
      await t.http().post('/v1/auth/logout').set(bearer(web.token)).expect(204)
      await t.http().get('/v1/me').set(bearer(web.token)).expect(401)
      await t.http().get('/v1/me').set(bearer(phone)).expect(200)
    })

    it('토큰 없으면 401', async () => {
      await t.http().post('/v1/auth/logout').expect(401)
    })
  })

  describe('DELETE /v1/me', () => {
    it('훅 → 계정 삭제, 딸린 행은 전부 cascade, 다른 사람은 그대로', async () => {
      const me = await signIn(t, 'a@example.com')
      const other = await signIn(t, 'b@example.com')
      await t.db.identity.create({ data: { userId: me.userId, provider: 'EMAIL', subject: 'a@example.com', email: 'a@example.com' } })
      await t.db.build.create({ data: { userId: me.userId, id: 'b1', payload: { mode: 'aram' }, rev: 1n } })
      await t.db.authFlow.create({
        data: { state: 's', googleVerifier: 'v', clientChallenge: 'c', platform: 'WEB', userId: me.userId, expiresAt: t.clock.now() },
      })
      const called: string[] = []
      accounts.onBeforeDelete(async (id) => {
        called.push(id)
      })
      accounts.onBeforeDelete(async () => {
        throw new Error('애플 서버 다운')
      })

      await t.http().delete('/v1/me').set(bearer(me.token)).expect(204)

      expect(called).toEqual([me.userId])
      const where = { where: { userId: me.userId } }
      expect(
        await Promise.all([
          t.db.user.count({ where: { id: me.userId } }),
          t.db.identity.count(where),
          t.db.session.count(where),
          t.db.build.count(where),
          t.db.authFlow.count(where),
        ]),
      ).toEqual([0, 0, 0, 0, 0])
      await t.http().get('/v1/me').set(bearer(me.token)).expect(401)
      await t.http().get('/v1/me').set(bearer(other.token)).expect(200)
    })

    it('토큰 없으면 401', async () => {
      await t.http().delete('/v1/me').expect(401)
    })
  })

  it('만료 세션은 다음 로그인 때 지워진다', async () => {
    await signIn(t, 'old@example.com')
    t.clock.advance(90 * 24 * 3_600_000 + 1)
    await signIn(t, 'new@example.com')
    expect(await t.db.session.count()).toBe(1)
  })
})
