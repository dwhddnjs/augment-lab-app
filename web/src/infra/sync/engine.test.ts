import { afterEach, describe, expect, it, vi } from 'vitest'
import type { SyncRequest, SyncResponse } from '../../core/sync/sync.ts'
import { ApiError, type ApiClient } from '../api/client.ts'
import { createKv } from '../kv.ts'
import { createBuildStore } from '../storage/build-store.ts'
import { createSyncEngine } from './engine.ts'

const draft = { mode: 'aram' as const, championId: 'Garen', augmentIds: [], itemIds: [] }

/** 메모리 kv + 진짜 빌드 저장소 + 가짜 서버(빌드 id 집합과 rev만 흉내) */
function setup(opts: { userId?: string | null } = {}) {
  const disk = new Map<string, string>()
  const kv = createKv(() => ({
    getItem: (k) => disk.get(k) ?? null,
    setItem: (k, v) => void disk.set(k, v),
    removeItem: (k) => void disk.delete(k),
  }))
  let t = 1_787_184_000_000
  const builds = createBuildStore(kv, () => (t += 1000))
  const server = new Map<string, unknown>()
  const sent: SyncRequest[] = []
  let inFlight = 0
  let maxInFlight = 0
  let fail: ApiError | null = null
  const api: ApiClient = {
    async request<T>(_m: string, _p: string, body?: unknown) {
      const req = body as SyncRequest
      sent.push(req)
      inFlight++
      maxInFlight = Math.max(maxInFlight, inFlight)
      await new Promise((r) => setTimeout(r, 5))
      inFlight--
      if (fail) throw fail
      for (const b of req.puts) server.set(b.id, b)
      for (const id of req.dels) server.delete(id)
      const touched = new Set([...req.puts.map((b) => b.id), ...req.dels])
      // 흉내는 cursor 0(전부 받기)만 changes를 준다 — 실제 규칙은 서버 통합 테스트(S-06)와 sync-cases가 본다
      const changes = req.cursor === 0 ? [...server.entries()].filter(([id]) => !touched.has(id)).map(([id, build]) => ({ id, build })) : []
      return { cursor: server.size + 1, changes, rejected: [], reset: false } satisfies SyncResponse as T
    },
  }
  const user = { id: opts.userId === undefined ? 'u1' : opts.userId }
  const engine = createSyncEngine({ kv, builds, api, userId: () => user.id, lock: (fn) => fn(), now: () => t })
  return {
    disk, kv, builds, server, sent, engine, user,
    maxInFlight: () => maxInFlight,
    setFail: (e: ApiError | null) => (fail = e),
    advance: (ms: number) => (t += ms),
    state: () => JSON.parse(disk.get('sync:state') ?? 'null'),
  }
}

afterEach(() => vi.useRealTimers())

describe('동기화 실행기', () => {
  it('첫 sync — 로컬을 올리고 서버 것을 받아 합친 뒤 상태를 쓴다', async () => {
    const s = setup()
    const mine = s.builds.save(draft)
    s.server.set('r1', { ...draft, id: 'r1', createdAt: '2030-01-01T00:00:00.000Z' })
    await s.engine.run({ force: true })
    expect(s.sent[0]!.puts.map((b) => b.id)).toEqual([mine.id])
    expect(s.builds.list().map((b) => b.id)).toEqual(['r1', mine.id])
    expect(s.state()).toMatchObject({ userId: 'u1', synced: expect.arrayContaining(['r1', mine.id]) })
  })

  it('로그아웃 상태면 아무것도 안 한다', async () => {
    const s = setup({ userId: null })
    await s.engine.run({ force: true })
    expect(s.sent).toHaveLength(0)
  })

  it('빌드 변경 계기는 보낼 게 있을 때만, 2초 디바운스', async () => {
    vi.useFakeTimers()
    const s = setup()
    const p = s.engine.run({ force: true })
    await vi.runAllTimersAsync()
    await p
    s.engine.onBuildsChanged()
    await vi.advanceTimersByTimeAsync(2500)
    expect(s.sent).toHaveLength(1) // 보낼 게 없어 안 보냄
    s.builds.save(draft)
    s.engine.onBuildsChanged()
    s.engine.onBuildsChanged()
    await vi.advanceTimersByTimeAsync(1500)
    expect(s.sent).toHaveLength(1)
    await vi.advanceTimersByTimeAsync(1000)
    await vi.runAllTimersAsync()
    expect(s.sent).toHaveLength(2)
  })

  it('한 번에 하나 — 도는 중의 계기는 끝난 뒤 한 번으로 합친다', async () => {
    const s = setup()
    s.builds.save(draft)
    const a = s.engine.run({ force: true })
    void s.engine.run({ force: true })
    void s.engine.run({ force: true })
    await a
    expect(s.maxInFlight()).toBe(1)
    expect(s.sent).toHaveLength(2)
  })

  it('more면 곧바로 이어서 — 200개 넘는 첫 업로드', async () => {
    const s = setup()
    for (let i = 0; i < 250; i++) s.builds.save(draft)
    await s.engine.run({ force: true })
    expect(s.sent.map((r) => r.puts.length)).toEqual([200, 50])
    expect(s.server.size).toBe(250)
  })

  it('429 — Retry-After 동안 계기를 무시, 실패는 상태를 안 바꾼다', async () => {
    const s = setup()
    s.builds.save(draft)
    s.setFail(new ApiError(429, 'rate_limited', 30))
    await s.engine.run({ force: true })
    expect(s.state()).toBeNull()
    s.setFail(null)
    await s.engine.run({ force: true })
    expect(s.sent).toHaveLength(1)
    s.advance(31_000)
    await s.engine.run({ force: true })
    expect(s.sent).toHaveLength(2)
    expect(s.state()).not.toBeNull()
  })

  it('빌드 합치기가 실패하면 상태를 쓰지 않는다(다음 sync가 같은 changes를 다시 받는다)', async () => {
    const s = setup()
    s.server.set('r1', { ...draft, id: 'r1', createdAt: '2030-01-01T00:00:00.000Z' })
    const merge = vi.spyOn(s.builds, 'merge').mockImplementation(() => {
      throw new Error('full')
    })
    await s.engine.run({ force: true })
    expect(s.state()).toBeNull()
    merge.mockRestore()
  })

  it('응답을 기다리는 사이 로그아웃하면 상태를 쓰지 않는다', async () => {
    const s = setup()
    const p = s.engine.run({ force: true })
    s.user.id = null
    await p
    expect(s.state()).toBeNull()
  })

  it('깨진 저장소 — 지우지 않고 cursor 0으로 받아 복구한다', async () => {
    const s = setup()
    s.server.set('r1', { ...draft, id: 'r1', createdAt: '2030-01-01T00:00:00.000Z' })
    s.disk.set('sync:state', JSON.stringify({ userId: 'u1', cursor: 9, synced: ['r1'] }))
    s.disk.set('builds:v1', '{깨짐')
    s.builds.reload()
    await s.engine.run({ force: true })
    expect(s.sent[0]).toEqual({ cursor: 0, puts: [], dels: [] })
    expect(s.server.has('r1')).toBe(true)
    expect(s.builds.list().map((b) => b.id)).toEqual(['r1'])
  })
})
