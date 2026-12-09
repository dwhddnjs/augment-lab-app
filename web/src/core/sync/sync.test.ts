// 공용 시나리오(spec sync-cases.json) — iOS·Android와 같은 표를 그대로 읽는다
import { describe, expect, it } from 'vitest'
import cases from '../../../../docs/migration/spec/sync-cases.json'
import type { SavedBuild } from '../storage/builds.ts'
import { applySync, parseSyncState, prepareSync, type SyncChange, type SyncState } from './sync.ts'

const build = (id: string, mode = 'aram') =>
  ({ id, mode, championId: 'Ahri', augmentIds: [], itemIds: [], createdAt: '2026-12-09T00:00:00.000Z' }) as unknown as SavedBuild
const sorted = (xs: readonly string[]) => [...xs].sort()
const sortedState = (s: SyncState) => ({ ...s, synced: sorted(s.synced) })

describe('prepareSync', () => {
  for (const c of cases.prepare) {
    it(c.name, () => {
      const local = { builds: c.local.ids.map((id) => build(id)), readFailed: c.local.readFailed, corrupt: c.local.corrupt }
      const r = prepareSync(local, c.state, c.userId, (c as { maxPuts?: number }).maxPuts)
      const e = c.expect as { kind: string; cursor: number; puts: string[]; dels: string[]; more: boolean; state: SyncState }
      if (e.kind === 'skip') return expect(r).toEqual({ kind: 'skip' })
      if (r.kind !== 'send') throw new Error('send여야 한다')
      expect(r.request.cursor).toBe(e.cursor)
      expect(r.request.puts.map((b) => b.id)).toEqual(e.puts)
      expect(sorted(r.request.dels)).toEqual(sorted(e.dels))
      expect(r.more).toBe(e.more)
      expect(sortedState(r.state)).toEqual(sortedState(e.state))
    })
  }
})

describe('applySync', () => {
  for (const c of cases.apply) {
    it(c.name, () => {
      const changes = c.response.changes.map((ch): SyncChange => {
        const x = ch as { id: string; deleted?: boolean; mode?: string }
        return x.deleted ? { id: x.id, deleted: true } : { id: x.id, build: build(x.id, x.mode) }
      })
      const sent = { puts: c.request.puts.map((id) => ({ id })), dels: c.request.dels, more: c.request.more }
      const r = applySync(c.state, sent, { ...c.response, changes }, c.localNow)
      expect(sorted(r.merge.puts.map((b) => b.id))).toEqual(sorted(c.expect.merge.puts))
      expect(sorted(r.merge.dels)).toEqual(sorted(c.expect.merge.dels))
      expect(sortedState(r.state)).toEqual(sortedState(c.expect.state))
      expect(r.again).toBe(c.expect.again)
    })
  }

  it('시나리오 표 20개', () => expect(cases.prepare.length + cases.apply.length).toBe(20))

  it('받은 빌드는 id·createdAt·모르는 필드 그대로', () => {
    const remote = { ...build('r1'), createdAt: '2025-01-01T00:00:00.000Z', future: 1 }
    const r = applySync({ userId: 'u', cursor: 0, synced: [] }, { puts: [], dels: [], more: false }, { cursor: 1, changes: [{ id: 'r1', build: remote }], rejected: [], reset: false }, [])
    expect(r.merge.puts).toEqual([remote])
  })
})

describe('parseSyncState', () => {
  it('정상·없음·깨짐', () => {
    expect(parseSyncState('{"userId":"u","cursor":3,"synced":["a"]}')).toEqual({ userId: 'u', cursor: 3, synced: ['a'] })
    for (const raw of [null, '', '{', '[]', '{"userId":"u","cursor":"3","synced":[]}', '{"userId":"u","cursor":1,"synced":[1]}'])
      expect(parseSyncState(raw)).toBeNull()
  })
})
