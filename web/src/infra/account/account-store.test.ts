import { describe, expect, it } from 'vitest'
import { createKv } from '../kv.ts'
import { createAccountStore, parseSession, type Session, SESSION_KEY, SYNC_STATE_KEY } from './account-store.ts'

const SESSION: Session = { token: 't'.repeat(43), expiresAt: '2027-03-09T00:00:00.000Z', user: { id: 'u1', email: 'a@example.com' } }

function setup(reply: (url: string, init: RequestInit) => Response = () => new Response(null, { status: 204 })) {
  const m = new Map<string, string>()
  const storage = { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) }
  const events = new EventTarget()
  const calls: Array<{ url: string; init: RequestInit }> = []
  const make = () =>
    createAccountStore(createKv(() => storage, events), {
      baseUrl: 'https://api.example',
      fetch: async (url, init) => {
        calls.push({ url: String(url), init: init! })
        return reply(String(url), init!)
      },
    })
  /** 다른 탭이 저장소를 바꾼 것처럼 */
  const otherTab = (key: string, value: string | null) => {
    if (value === null) m.delete(key)
    else m.set(key, value)
    events.dispatchEvent(Object.assign(new Event('storage'), { key }))
  }
  return { m, make, calls, otherTab }
}

describe('parseSession', () => {
  it('모양이 맞을 때만', () => {
    expect(parseSession(JSON.stringify(SESSION))).toEqual(SESSION)
    expect(parseSession(null)).toBeNull()
    expect(parseSession('{bad')).toBeNull()
    expect(parseSession('null')).toBeNull()
    expect(parseSession(JSON.stringify({ token: 'x', user: { id: 'u' } }))).toBeNull()
  })
})

describe('계정 저장소', () => {
  it('로그인 → 저장, 새 인스턴스가 복원, 같은 값이면 같은 스냅샷', () => {
    const { m, make } = setup()
    const a = make()
    expect(a.getSnapshot()).toEqual({ status: 'signedOut', expired: false })
    let n = 0
    a.subscribe(() => n++)
    a.signIn(SESSION)
    expect(n).toBe(1)
    expect(JSON.parse(m.get(SESSION_KEY)!)).toEqual(SESSION)
    expect(a.getSnapshot()).toEqual({ status: 'signedIn', user: SESSION.user })
    expect(a.getSnapshot()).toBe(a.getSnapshot())
    expect(a.token()).toBe(SESSION.token)
    expect(make().getSnapshot()).toEqual({ status: 'signedIn', user: SESSION.user })
  })

  it('깨진 저장값은 로그아웃 상태', () => {
    const { m, make } = setup()
    m.set(SESSION_KEY, '{oops')
    expect(make().getSnapshot().status).toBe('signedOut')
  })

  it('로그아웃 — 서버에 알리고 session·sync:state만 지운다(빌드는 남김), 서버 실패여도 진행', async () => {
    const { m, make, calls } = setup(() => new Response(null, { status: 500 }))
    const a = make()
    a.signIn(SESSION)
    m.set(SYNC_STATE_KEY, '{}')
    m.set('builds:v1', '[1]')
    await a.signOut()
    expect(calls.map((c) => [c.init.method, c.url, c.init.keepalive])).toEqual([['POST', 'https://api.example/v1/auth/logout', true]])
    expect([...m.keys()]).toEqual(['builds:v1'])
    expect(a.getSnapshot()).toEqual({ status: 'signedOut', expired: false })
  })

  it('로컬 로그아웃은 서버를 부르지 않는다', async () => {
    const { make, calls } = setup()
    const a = make()
    a.signIn(SESSION)
    await a.signOut({ local: true })
    expect(calls).toHaveLength(0)
    expect(a.token()).toBeNull()
  })

  it('탈퇴 — 성공하면 로컬도 지우고, 실패면 그대로 두고 던진다', async () => {
    let status = 500
    const { m, make, calls } = setup(() => new Response(status === 204 ? null : '{"error":{"code":"internal"}}', { status }))
    const a = make()
    a.signIn(SESSION)
    m.set('builds:v1', '[1]')
    await expect(a.deleteAccount()).rejects.toMatchObject({ status: 500, code: 'internal' })
    expect(a.getSnapshot().status).toBe('signedIn')
    status = 204
    await a.deleteAccount()
    expect(calls.at(-1)!.init).toMatchObject({ method: 'DELETE', headers: { Authorization: `Bearer ${SESSION.token}` } })
    expect([...m.keys()]).toEqual(['builds:v1'])
  })

  it('401 → 로컬 로그아웃 + expired 한 번, 다시 로그인하면 풀린다', async () => {
    const { m, make } = setup(() => new Response('{"error":{"code":"unauthorized"}}', { status: 401 }))
    const a = make()
    a.signIn(SESSION)
    m.set(SYNC_STATE_KEY, '{}')
    await expect(a.api.request('GET', '/v1/me')).rejects.toMatchObject({ status: 401 })
    expect(a.getSnapshot()).toEqual({ status: 'signedOut', expired: true })
    expect(m.has(SYNC_STATE_KEY)).toBe(false)
    a.dismissExpired()
    expect(a.getSnapshot()).toEqual({ status: 'signedOut', expired: false })
    await expect(a.api.request('GET', '/v1/me')).rejects.toMatchObject({ status: 401 })
    a.signIn(SESSION)
    expect(a.getSnapshot().status).toBe('signedIn')
  })

  it('다른 탭의 로그인·로그아웃을 따라간다', () => {
    const { make, otherTab } = setup()
    const a = make()
    let n = 0
    const off = a.subscribe(() => n++)
    otherTab(SESSION_KEY, JSON.stringify(SESSION))
    expect(n).toBe(1)
    expect(a.getSnapshot()).toEqual({ status: 'signedIn', user: SESSION.user })
    otherTab('builds:v1', '[]')
    expect(n).toBe(1)
    otherTab(SESSION_KEY, null)
    expect(a.getSnapshot().status).toBe('signedOut')
    off()
    otherTab(SESSION_KEY, JSON.stringify(SESSION))
    expect(n).toBe(2)
  })
})
