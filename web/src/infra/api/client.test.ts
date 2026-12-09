import { describe, expect, it, vi } from 'vitest'
import { ApiError, createApiClient, toApiError } from './client.ts'

const json = (status: number, body: unknown, headers: Record<string, string> = {}) =>
  new Response(body === undefined ? null : JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json', ...headers } })

function setup(reply: () => Response | Promise<Response>, token: string | null = 'tok') {
  const calls: Array<{ url: string; init: RequestInit }> = []
  const auth = { current: token, token: () => auth.current, expire: vi.fn() }
  const api = createApiClient({
    baseUrl: 'https://api.example',
    auth,
    fetch: async (url, init) => {
      calls.push({ url: String(url), init: init! })
      return reply()
    },
  })
  return { api, calls, auth }
}

describe('오류 해석', () => {
  it('{error:{code}} → code, 아니면 http_<status>, 429는 Retry-After', async () => {
    expect(await toApiError(json(400, { error: { code: 'invalid_code' } }))).toMatchObject({ status: 400, code: 'invalid_code' })
    expect(await toApiError(new Response('<html>', { status: 502 }))).toMatchObject({ status: 502, code: 'http_502' })
    const r = await toApiError(json(429, { error: { code: 'rate_limited' } }, { 'Retry-After': '60' }))
    expect(r).toMatchObject({ code: 'rate_limited', retryAfter: 60 })
    expect((await toApiError(json(400, { error: { code: 'x' } }, { 'Retry-After': '9' }))).retryAfter).toBeUndefined()
  })
})

describe('createApiClient', () => {
  it('Bearer·JSON 본문·keepalive, 200은 JSON', async () => {
    const { api, calls } = setup(() => json(200, { cursor: 3 }))
    expect(await api.request('POST', '/v1/sync', { cursor: 0 }, { keepalive: true })).toEqual({ cursor: 3 })
    expect(calls[0]!.url).toBe('https://api.example/v1/sync')
    expect(calls[0]!.init).toMatchObject({
      method: 'POST',
      headers: { Authorization: 'Bearer tok', 'Content-Type': 'application/json' },
      body: '{"cursor":0}',
      keepalive: true,
    })
  })

  it('토큰·본문이 없으면 헤더도 없다, 204는 undefined', async () => {
    const { api, calls } = setup(() => new Response(null, { status: 204 }), null)
    expect(await api.request('POST', '/v1/auth/email/start')).toBeUndefined()
    expect(calls[0]!.init.headers).toEqual({})
    expect(calls[0]!.init.body).toBeUndefined()
  })

  it('실패 응답은 ApiError', async () => {
    const { api } = setup(() => json(400, { error: { code: 'bad_request' } }))
    await expect(api.request('GET', '/v1/me')).rejects.toEqual(new ApiError(400, 'bad_request'))
  })

  it('네트워크 오류 → status 0 network, 주소 없음 → not_configured', async () => {
    const { api } = setup(() => Promise.reject(new TypeError('Failed to fetch')))
    await expect(api.request('GET', '/v1/me')).rejects.toMatchObject({ status: 0, code: 'network' })
    const none = createApiClient({ baseUrl: '', auth: { token: () => null, expire: () => {} }, fetch: vi.fn() })
    await expect(none.request('GET', '/v1/me')).rejects.toMatchObject({ status: 0, code: 'not_configured' })
  })

  it('401 → 보낸 토큰이 지금 토큰일 때만 expire', async () => {
    const a = setup(() => json(401, { error: { code: 'unauthorized' } }))
    await expect(a.api.request('GET', '/v1/me')).rejects.toMatchObject({ status: 401 })
    expect(a.auth.expire).toHaveBeenCalledOnce()

    // 요청 도중 다른 계정으로 로그인했으면 새 세션을 지우지 않는다
    const b = setup(() => {
      b.auth.current = 'new-token'
      return json(401, { error: { code: 'unauthorized' } })
    })
    await expect(b.api.request('GET', '/v1/me')).rejects.toMatchObject({ status: 401 })
    expect(b.auth.expire).not.toHaveBeenCalled()

    // 토큰 없이 받은 401(로그인 전)도 아무것도 안 한다
    const c = setup(() => json(401, { error: { code: 'unauthorized' } }), null)
    await expect(c.api.request('GET', '/v1/me')).rejects.toMatchObject({ status: 401 })
    expect(c.auth.expire).not.toHaveBeenCalled()
  })
})
