// S-06: POST /v1/sync — spec/sync.md §6 시나리오 전부
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { SessionService } from '../../src/session/session.service'
import { createTestApp, resetDb, signIn, type TestApp } from '../helpers/app'

const build = (id: string, extra: Record<string, unknown> = {}) => ({ id, mode: 'aram', createdAt: '2026-12-09T00:00:00.000Z', ...extra })

describe('POST /v1/sync', () => {
  let t: TestApp
  beforeAll(async () => {
    t = await createTestApp()
  })
  afterAll(() => t.close())
  beforeEach(() => resetDb(t))

  const sync = async (token: string, body: { cursor: number; puts?: unknown[]; dels?: string[] }, status = 200) =>
    (
      await t
        .http()
        .post('/v1/sync')
        .set('Authorization', `Bearer ${token}`)
        .send({ puts: [], dels: [], ...body })
        .expect(status)
    ).body

  it('두 기기 왕복: A put → B 받음 → B del → A 받음', async () => {
    const a = await signIn(t, 'a@example.com', 'ios')
    const b = (await t.app.get(SessionService).issueSession(a.userId, 'web')).token

    const r1 = await sync(a.token, { cursor: 0, puts: [build('x', { future: { keep: true } })] })
    expect(r1).toEqual({ cursor: 1, changes: [], rejected: [], reset: false })

    const r2 = await sync(b, { cursor: 0 })
    expect(r2).toEqual({ cursor: 1, changes: [{ id: 'x', build: build('x', { future: { keep: true } }) }], rejected: [], reset: false })

    const r3 = await sync(b, { cursor: r2.cursor, dels: ['x'] })
    expect(r3).toEqual({ cursor: 2, changes: [], rejected: [], reset: false })

    const r4 = await sync(a.token, { cursor: r1.cursor })
    expect(r4).toEqual({ cursor: 2, changes: [{ id: 'x', deleted: true }], rejected: [], reset: false })
    const row = await t.db.build.findFirstOrThrow({ where: { userId: a.userId, id: 'x' } })
    expect([row.payload, row.deletedAt]).toEqual([null, t.clock.now()])
  })

  it('동시 sync 2개에서 변경을 놓치지 않는다 — cursor가 겹치지 않는다', async () => {
    const a = await signIn(t)
    const [r1, r2] = await Promise.all([sync(a.token, { cursor: 0, puts: [build('p')] }), sync(a.token, { cursor: 0, puts: [build('q')] })])
    expect([r1.cursor, r2.cursor].sort()).toEqual([1, 2])
    const [first, second] = r1.cursor === 1 ? [r1, r2] : [r2, r1]
    const firstId = first === r1 ? 'p' : 'q'
    const secondId = firstId === 'p' ? 'q' : 'p'
    expect(first.changes).toEqual([])
    expect(second.changes).toEqual([{ id: firstId, build: build(firstId) }])
    // 먼저 끝난 쪽은 다음 sync에서 나중 것을 받는다
    expect((await sync(a.token, { cursor: first.cursor })).changes).toEqual([{ id: secondId, build: build(secondId) }])
  })

  it('지운 빌드를 다시 put하면 되살아난다(다른 기기에도 전달)', async () => {
    const a = await signIn(t)
    await sync(a.token, { cursor: 0, puts: [build('x')] })
    await sync(a.token, { cursor: 1, dels: ['x'] })
    const r = await sync(a.token, { cursor: 2, puts: [build('x', { v: 2 })] })
    expect(r).toEqual({ cursor: 3, changes: [], rejected: [], reset: false })
    expect((await sync(a.token, { cursor: 0 })).changes).toEqual([{ id: 'x', build: build('x', { v: 2 }) }])
  })

  it('살아 있는 빌드를 다시 put해도 그대로(불변) — rev도 안 오른다', async () => {
    const a = await signIn(t)
    await sync(a.token, { cursor: 0, puts: [build('x')] })
    expect(await sync(a.token, { cursor: 1, puts: [build('x', { v: 2 })] })).toEqual({ cursor: 1, changes: [], rejected: [], reset: false })
    expect((await sync(a.token, { cursor: 0 })).changes).toEqual([{ id: 'x', build: build('x') }])
  })

  it('모르는 id·이미 지운 id의 del은 무시(지운 표시를 만들지 않는다)', async () => {
    const a = await signIn(t)
    await sync(a.token, { cursor: 0, puts: [build('x')] })
    await sync(a.token, { cursor: 1, dels: ['x'] })
    expect(await sync(a.token, { cursor: 2, dels: ['x', 'ghost'] })).toEqual({ cursor: 2, changes: [], rejected: [], reset: false })
    expect(await t.db.build.count({ where: { userId: a.userId } })).toBe(1)
  })

  it('cursor > build_rev(서버 되돌림) → reset, 아무것도 적용 안 함', async () => {
    const a = await signIn(t)
    await sync(a.token, { cursor: 0, puts: [build('x')] })
    const r = await sync(a.token, { cursor: 99, puts: [build('y')], dels: ['x'] })
    expect(r).toEqual({ cursor: 1, changes: [], rejected: [], reset: true })
    const rows = await t.db.build.findMany({ where: { userId: a.userId } })
    expect(rows.map((b) => [b.id, b.deletedAt])).toEqual([['x', null]])
  })

  it('거부 3종 — invalid·too_large·limit(거부해도 나머지는 적용)', async () => {
    const a = await signIn(t)
    const r = await sync(a.token, {
      cursor: 0,
      puts: [build('ok'), { id: 'no-date' }, build('big', { pad: 'x'.repeat(9000) }), 'junk', build('ok2')],
    })
    expect(r).toEqual({
      cursor: 2,
      changes: [],
      rejected: [
        { id: 'no-date', code: 'invalid' },
        { id: 'big', code: 'too_large' },
      ],
      reset: false,
    })

    await t.db.build.createMany({
      data: Array.from({ length: 1998 }, (_, i) => ({ userId: a.userId, id: `f${i}`, payload: build(`f${i}`), rev: 2n })),
    })
    const full = await sync(a.token, { cursor: 2, puts: [build('over'), build('ok')] })
    expect(full.rejected).toEqual([{ id: 'over', code: 'limit' }])
    // 하나 지우면 다시 들어간다
    const again = await sync(a.token, { cursor: full.cursor, dels: ['f0'], puts: [build('over')] })
    expect(again.rejected).toEqual([{ id: 'over', code: 'limit' }]) // puts가 dels보다 먼저 적용된다
    expect((await sync(a.token, { cursor: again.cursor, puts: [build('over')] })).rejected).toEqual([])
  })

  it('cursor 0이면 지운 표시는 빼고 살아 있는 것만', async () => {
    const a = await signIn(t)
    await sync(a.token, { cursor: 0, puts: [build('x'), build('y')] })
    await sync(a.token, { cursor: 2, dels: ['x'] })
    expect((await sync(a.token, { cursor: 0 })).changes).toEqual([{ id: 'y', build: build('y') }])
    expect((await sync(a.token, { cursor: 2 })).changes).toEqual([{ id: 'x', deleted: true }])
  })

  it('이번 요청이 바꾼 id는 changes에 없고, 나머지는 rev 순', async () => {
    const a = await signIn(t)
    await sync(a.token, { cursor: 0, puts: [build('x'), build('y')] })
    const r = await sync(a.token, { cursor: 0, puts: [build('z')], dels: ['x'] })
    expect(r.changes).toEqual([{ id: 'y', build: build('y') }])
    expect((await sync(a.token, { cursor: 0 })).changes.map((c: { id: string }) => c.id)).toEqual(['y', 'z'])
  })

  it('다른 사용자의 빌드는 절대 안 보인다(같은 빌드 id여도)', async () => {
    const a = await signIn(t, 'a@example.com')
    const b = await signIn(t, 'b@example.com')
    await sync(a.token, { cursor: 0, puts: [build('same', { owner: 'a' })] })
    expect(await sync(b.token, { cursor: 0 })).toEqual({ cursor: 0, changes: [], rejected: [], reset: false })
    await sync(b.token, { cursor: 0, puts: [build('same', { owner: 'b' })], dels: [] })
    await sync(b.token, { cursor: 1, dels: ['same'] })
    expect((await sync(a.token, { cursor: 0 })).changes).toEqual([{ id: 'same', build: build('same', { owner: 'a' }) }])
  })

  it('탈퇴하면 빌드 행이 cascade로 사라진다', async () => {
    const a = await signIn(t)
    await sync(a.token, { cursor: 0, puts: [build('x'), build('y')] })
    await t.db.user.delete({ where: { id: a.userId } })
    expect(await t.db.build.count({ where: { userId: a.userId } })).toBe(0)
  })

  it('입력 검증 400, 토큰 없으면 401', async () => {
    const a = await signIn(t)
    for (const body of [{ cursor: -1 }, { cursor: 0, puts: Array(201).fill(build('x')) }, { cursor: 0, dels: [1] }, {}]) {
      const r = await t.http().post('/v1/sync').set('Authorization', `Bearer ${a.token}`).send(body)
      expect([r.status, r.body]).toEqual([400, { error: { code: 'bad_request' } }])
    }
    await t.http().post('/v1/sync').send({ cursor: 0, puts: [], dels: [] }).expect(401)
  })

  it('빌드 2,000개 사용자의 cursor 0 동기화가 1초 안', async () => {
    const a = await signIn(t)
    await t.db.build.createMany({
      data: Array.from({ length: 2000 }, (_, i) => ({ userId: a.userId, id: `b${i}`, payload: build(`b${i}`, { items: [1, 2, 3, 4, 5, 6] }), rev: BigInt(i + 1) })),
    })
    await t.db.user.update({ where: { id: a.userId }, data: { buildRev: 2000n } })
    const t0 = performance.now()
    const r = await sync(a.token, { cursor: 0 })
    const ms = performance.now() - t0
    console.log(`cursor 0 동기화 2,000개: ${ms.toFixed(0)}ms`)
    expect(r.changes).toHaveLength(2000)
    expect(ms).toBeLessThan(1000)
  })
})
