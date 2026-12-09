// 빌드 동기화 순수 함수(spec sync.md §3) — 저장소·네트워크 없음. iOS·Android와 같은 시나리오 표(sync-cases.json)로 검사한다.
import { parseBuilds, type SavedBuild } from '../storage/builds.ts'

/** `sync:state` — 서버와 마지막으로 맞춘 빌드 id 집합 */
export type SyncState = { userId: string; cursor: number; synced: string[] }
export type SyncRequest = { cursor: number; puts: SavedBuild[]; dels: string[] }
export type SyncChange = { id: string; build: unknown } | { id: string; deleted: true }
export type SyncResponse = { cursor: number; changes: SyncChange[]; rejected: { id: string; code: string }[]; reset: boolean }

export type LocalBuilds = { builds: SavedBuild[]; readFailed: boolean; corrupt: boolean }
export type Prepared = { kind: 'skip' } | { kind: 'send'; request: SyncRequest; more: boolean; state: SyncState }
export type Applied = { merge: { puts: SavedBuild[]; dels: string[] }; state: SyncState; again: boolean }

const fresh = (userId: string): SyncState => ({ userId, cursor: 0, synced: [] })

/** `sync:state` 원문 → 상태. 없거나 깨졌으면 null */
export function parseSyncState(raw: string | null): SyncState | null {
  try {
    const s = raw ? (JSON.parse(raw) as Partial<SyncState>) : null
    const ok =
      typeof s?.userId === 'string' &&
      Number.isInteger(s.cursor) &&
      Array.isArray(s.synced) &&
      s.synced.every((id) => typeof id === 'string')
    return ok ? (s as SyncState) : null
  } catch {
    return null
  }
}

/** 로컬과 synced를 비교해 보낼 것을 만든다. 깨진 저장소는 "전부 지움"으로 읽지 않고 서버에서 전부 받는다 */
export function prepareSync(local: LocalBuilds, state: SyncState | null, userId: string, maxPuts = 200): Prepared {
  const base = state && state.userId === userId ? state : fresh(userId)
  if (local.readFailed) return { kind: 'skip' }
  if (local.corrupt) return { kind: 'send', request: { cursor: 0, puts: [], dels: [] }, more: false, state: fresh(userId) }
  const synced = new Set(base.synced)
  const localIds = new Set(local.builds.map((b) => b.id))
  const pending = local.builds.filter((b) => !synced.has(b.id))
  return {
    kind: 'send',
    request: { cursor: base.cursor, puts: pending.slice(0, maxPuts), dels: base.synced.filter((id) => !localIds.has(id)) },
    more: pending.length > maxPuts,
    state: base,
  }
}

/** 응답 → 로컬에 합칠 것과 새 상태. localNow = 응답을 받은 뒤 다시 읽은 로컬 id */
export function applySync(
  state: SyncState,
  sent: { puts: readonly { id: string }[]; dels: readonly string[]; more: boolean },
  response: SyncResponse,
  localNow: readonly string[],
): Applied {
  if (response.reset) return { merge: { puts: [], dels: [] }, state: fresh(state.userId), again: true }
  const before = new Set(state.synced)
  const local = new Set(localNow)
  const synced = new Set(state.synced)
  for (const b of sent.puts) synced.add(b.id) // 거부된 것도 — 무한 재시도 방지
  for (const id of sent.dels) synced.delete(id)

  const puts: SavedBuild[] = []
  const dels: string[] = []
  for (const c of response.changes) {
    if ('deleted' in c) {
      if (local.has(c.id)) dels.push(c.id)
      synced.delete(c.id)
      continue
    }
    const build = parseBuilds(JSON.stringify([c.build]))[0]
    if (!build || build.id !== c.id) continue // 이 앱이 못 읽는 빌드 — 받지도, synced에 넣지도 않는다
    if (!local.has(c.id) && before.has(c.id)) continue // 요청 뒤 사용자가 지움 → 다음 sync가 지운다
    if (!local.has(c.id)) puts.push(build)
    synced.add(c.id)
  }
  return { merge: { puts, dels }, state: { userId: state.userId, cursor: response.cursor, synced: [...synced] }, again: sent.more }
}
