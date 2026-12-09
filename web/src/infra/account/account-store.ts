// 계정 상태(spec/auth.md §1·§6) — localStorage `session`에 Session JSON. 다른 탭의 로그인·로그아웃도 따라간다.
// 로그아웃·401·탈퇴 모두 빌드는 남기고 session·sync:state만 지운다.
import { useSyncExternalStore } from 'react'
import { API_URL, type ApiClient, createApiClient } from '../api/client.ts'
import { kv as defaultKv, type Kv } from '../kv.ts'

export const SESSION_KEY = 'session'
export const SYNC_STATE_KEY = 'sync:state'

export type Session = { token: string; expiresAt: string; user: { id: string; email: string } }
export type AccountUser = Session['user']
export type AccountState =
  | { status: 'signedOut'; /** 401로 풀렸다 — "다시 로그인해 주세요"를 한 번 보여 준다(dismissExpired) */ expired: boolean }
  | { status: 'signedIn'; user: AccountUser }

export function parseSession(raw: string | null): Session | null {
  if (!raw) return null
  try {
    const s = JSON.parse(raw) as Partial<Session> | null
    const ok = typeof s?.token === 'string' && typeof s.user?.id === 'string' && typeof s.user.email === 'string'
    return ok ? (s as Session) : null
  } catch {
    return null
  }
}

export type AccountStore = {
  getSnapshot(): AccountState
  subscribe(onChange: () => void): () => void
  token(): string | null
  /** 로그인 응답(Session)을 저장 */
  signIn(session: Session): void
  /** local: 서버에 안 알리고 지우기. 아니면 POST /v1/auth/logout(실패해도 진행). 마지막 동기화는 부르는 쪽(W-72 flush)이 먼저 */
  signOut(opts?: { local?: boolean }): Promise<void>
  /** DELETE /v1/me → 성공하면 로컬 로그아웃. 실패면 ApiError를 던지고 그대로 */
  deleteAccount(): Promise<void>
  dismissExpired(): void
  /** 이 계정의 토큰을 다는 API 클라이언트 */
  api: ApiClient
}

const SIGNED_OUT: AccountState = { status: 'signedOut', expired: false }
const EXPIRED: AccountState = { status: 'signedOut', expired: true }

export function createAccountStore(kv: Kv, opts: { baseUrl: string; fetch?: typeof fetch }): AccountStore {
  const listeners = new Set<() => void>()
  const notify = () => listeners.forEach((l) => l())
  let expired = false
  // useSyncExternalStore는 같은 값이면 같은 객체를 원한다 → 원문이 같으면 이전 스냅샷
  let cache: { raw: string | null; expired: boolean; state: AccountState } | undefined

  const read = () => {
    const r = kv.get(SESSION_KEY)
    return r.ok ? r.value : null
  }
  const clear = () => {
    kv.remove(SESSION_KEY)
    kv.remove(SYNC_STATE_KEY)
  }

  const store: AccountStore = {
    getSnapshot() {
      const raw = read()
      if (cache && cache.raw === raw && cache.expired === expired) return cache.state
      const s = parseSession(raw)
      const state: AccountState = s ? { status: 'signedIn', user: { id: s.user.id, email: s.user.email } } : expired ? EXPIRED : SIGNED_OUT
      cache = { raw, expired, state }
      return state
    },
    subscribe(onChange) {
      listeners.add(onChange)
      const off = kv.subscribe(SESSION_KEY, onChange)
      return () => {
        listeners.delete(onChange)
        off()
      }
    },
    token: () => parseSession(read())?.token ?? null,
    signIn(session) {
      expired = false
      kv.set(SESSION_KEY, JSON.stringify(session))
      notify()
    },
    async signOut({ local = false } = {}) {
      if (!local && store.token()) await store.api.request('POST', '/v1/auth/logout', undefined, { keepalive: true }).catch(() => {})
      clear()
      notify()
    },
    async deleteAccount() {
      await store.api.request('DELETE', '/v1/me')
      clear()
      notify()
    },
    dismissExpired() {
      expired = false
      notify()
    },
    api: undefined as unknown as ApiClient,
  }
  store.api = createApiClient({
    baseUrl: opts.baseUrl,
    fetch: opts.fetch,
    auth: {
      token: store.token,
      expire() {
        clear()
        expired = true
        notify()
      },
    },
  })
  return store
}

/** 앱 전체 인스턴스. 서버(프리렌더)에선 kv가 늘 실패 → 로그아웃 상태 */
export const accountStore = createAccountStore(defaultKv, { baseUrl: API_URL })
/** 서버 API — 로그인돼 있으면 Bearer가 붙는다. W-71·W-72는 이것만 쓴다 */
export const api = accountStore.api

export function useAccount(): AccountState {
  return useSyncExternalStore(accountStore.subscribe, accountStore.getSnapshot, () => SIGNED_OUT)
}
