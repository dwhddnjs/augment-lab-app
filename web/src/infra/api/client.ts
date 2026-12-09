// 서버 API 클라이언트(spec/api.md §0·§2) — fetch + Bearer, 오류는 ApiError, 401이면 로컬 로그아웃
/** 서버 주소. 비어 있으면(.env 없음) 모든 요청이 not_configured */
export const API_URL = ((import.meta.env.VITE_API_URL as string | undefined) ?? '').replace(/\/+$/, '')

/** status 0 = 서버에 닿지 못함(code 'network') 또는 주소 없음('not_configured') */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    /** 429일 때 다시 해도 되는 때까지 초 */
    readonly retryAfter?: number,
  ) {
    super(code)
  }
}

export type ApiAuth = {
  token(): string | null
  /** 보낸 토큰이 401을 받았다 — 로컬 로그아웃 */
  expire(): void
}

export type RequestOptions = { keepalive?: boolean }

export type ApiClient = {
  request<T = unknown>(method: 'GET' | 'POST' | 'DELETE', path: string, body?: unknown, opts?: RequestOptions): Promise<T>
}

/** 응답 → ApiError. 본문이 {error:{code}}가 아니면 http_<status> */
export async function toApiError(res: Response): Promise<ApiError> {
  const body = (await res.json().catch(() => null)) as { error?: { code?: unknown } } | null
  const code = typeof body?.error?.code === 'string' ? body.error.code : `http_${res.status}`
  const wait = Number(res.headers.get('Retry-After'))
  return new ApiError(res.status, code, res.status === 429 && wait > 0 ? wait : undefined)
}

export function createApiClient(opts: { baseUrl: string; auth: ApiAuth; fetch?: typeof fetch }): ApiClient {
  const doFetch = opts.fetch ?? ((...a: Parameters<typeof fetch>) => fetch(...a))
  return {
    async request<T>(method: string, path: string, body?: unknown, ro: RequestOptions = {}) {
      if (!opts.baseUrl) throw new ApiError(0, 'not_configured')
      const token = opts.auth.token()
      const headers: Record<string, string> = {}
      if (token) headers.Authorization = `Bearer ${token}`
      if (body !== undefined) headers['Content-Type'] = 'application/json'
      let res: Response
      try {
        res = await doFetch(opts.baseUrl + path, {
          method,
          headers,
          body: body === undefined ? undefined : JSON.stringify(body),
          keepalive: ro.keepalive,
        })
      } catch {
        throw new ApiError(0, 'network')
      }
      // 요청 도중 다른 계정으로 바뀌었으면 새 세션은 건드리지 않는다
      if (res.status === 401 && token && opts.auth.token() === token) opts.auth.expire()
      if (!res.ok) throw await toApiError(res)
      if (res.status === 204) return undefined as T
      return (await res.json()) as T
    },
  }
}
