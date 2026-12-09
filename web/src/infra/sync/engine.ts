// 동기화 실행기(spec sync.md §3.3·§4) — 한 번에 하나, 탭끼리도 겹치지 않게(Web Locks). 화면·React 없음(useSync가 연결).
import { applySync, parseSyncState, prepareSync, type SyncResponse } from '../../core/sync/sync.ts'
import { ApiError, type ApiClient } from '../api/client.ts'
import { SYNC_STATE_KEY } from '../account/account-store.ts'
import type { Kv } from '../kv.ts'
import type { BuildStore } from '../storage/build-store.ts'

const DEBOUNCE_MS = 2000
const VISIBLE_AFTER_MS = 30_000
const MAX_AGAIN = 20

type Opts = { force: boolean; keepalive?: boolean }

export type SyncDeps = {
  kv: Kv
  builds: Pick<BuildStore, 'list' | 'merge' | 'readFailed' | 'corrupt'>
  api: ApiClient
  /** 로그인한 사용자 id, 아니면 null */
  userId(): string | null
  now?(): number
  /** 탭끼리 하나만 — 기본은 navigator.locks, 없으면 그냥 실행 */
  lock?(fn: () => Promise<void>): Promise<void>
}

const webLock = (fn: () => Promise<void>): Promise<void> =>
  typeof navigator !== 'undefined' && navigator.locks ? navigator.locks.request('augmentlab-sync', fn) : fn()

export function createSyncEngine(d: SyncDeps) {
  const now = d.now ?? Date.now
  const lock = d.lock ?? webLock
  let running: Promise<void> | null = null
  let queued: Opts | null = null
  let blockedUntil = 0
  let lastSyncAt = 0
  let timer: ReturnType<typeof setTimeout> | undefined

  /** prepare → POST → apply. again이면 곧바로 다시(최대 20번). force가 아니면 보낼 게 있을 때만 */
  async function once(opts: Opts) {
    for (let i = 0; i < MAX_AGAIN; i++) {
      const userId = d.userId()
      if (!userId) return
      // list()는 캐시 — 다른 탭의 변경은 storage 이벤트가 이미 다시 읽어 둔다(reload는 알림을 내 디바운스가 다시 돈다)
      const builds = d.builds.list()
      const stored = d.kv.get(SYNC_STATE_KEY)
      const prep = prepareSync({ builds, readFailed: d.builds.readFailed, corrupt: d.builds.corrupt }, parseSyncState(stored.ok ? stored.value : null), userId)
      if (prep.kind === 'skip') return
      const { puts, dels } = prep.request
      if (i === 0 && !opts.force && puts.length === 0 && dels.length === 0) return

      let res: SyncResponse
      try {
        res = await d.api.request<SyncResponse>('POST', '/v1/sync', prep.request, { keepalive: opts.keepalive })
      } catch (e) {
        // 네트워크·5xx는 다음 계기에. 429는 Retry-After까지 계기를 무시. 401은 api가 로컬 로그아웃
        if (e instanceof ApiError && e.status === 429) blockedUntil = now() + (e.retryAfter ?? 60) * 1000
        return
      }
      lastSyncAt = now()
      if (d.userId() !== userId) return // 도는 사이 로그아웃·다른 계정
      const r = applySync(prep.state, { puts, dels, more: prep.more }, res, d.builds.list().map((b) => b.id))
      try {
        d.builds.merge(r.merge.puts, r.merge.dels) // 먼저 빌드 — 실패하면 상태를 안 써서 다음 sync가 같은 changes를 다시 받는다
      } catch {
        return
      }
      if (d.userId() !== userId) return
      d.kv.set(SYNC_STATE_KEY, JSON.stringify(r.state))
      if (!r.again) return
    }
  }

  /** 도는 중이면 끝난 뒤 한 번 더(계기를 합친다). 끝날 때(뒤따른 한 번 포함)까지 기다리는 Promise */
  function run(opts: Opts): Promise<void> {
    if (!d.userId() || now() < blockedUntil) return running ?? Promise.resolve()
    if (running) {
      queued = { force: opts.force || (queued?.force ?? false), keepalive: opts.keepalive }
      return running
    }
    running = (async () => {
      let next: Opts | null = opts
      while (next) {
        queued = null
        const o: Opts = next
        await lock(() => once(o))
        next = queued
      }
    })().finally(() => {
      running = null
    })
    return running
  }

  const cancelTimer = () => clearTimeout(timer)

  return {
    run,
    /** 빌드 저장소가 바뀜 → 2초 디바운스, 보낼 게 있을 때만 */
    onBuildsChanged() {
      cancelTimer()
      timer = setTimeout(() => void run({ force: false }), DEBOUNCE_MS)
    },
    /** 탭이 다시 보임 — 마지막 sync 뒤 30초가 지났으면 */
    onVisible() {
      if (now() - lastSyncAt >= VISIBLE_AFTER_MS) void run({ force: true })
    },
    /** 탭이 숨음 — 보낼 게 있으면 keepalive로 바로 */
    onHidden() {
      cancelTimer()
      void run({ force: false, keepalive: true })
    },
    /** 지금 한 번 보내고 끝날 때까지(로그아웃 직전) */
    flush: () => run({ force: true }),
    stop: cancelTimer,
  }
}

export type SyncEngine = ReturnType<typeof createSyncEngine>
