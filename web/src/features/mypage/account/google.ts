// 구글 로그인 웹 쪽 순수 부분(spec/auth.md §3) — PKCE(Web Crypto), 시작 주소, 돌아온 #ticket 읽기
const b64url = (bytes: Uint8Array) => btoa(String.fromCharCode(...bytes)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')

/** 32바이트 난수 → base64url 43자 */
export function newVerifier(): string {
  return b64url(crypto.getRandomValues(new Uint8Array(32)))
}

/** base64url(sha256(verifier)) — RFC 7636 S256 */
export async function challengeOf(verifier: string): Promise<string> {
  return b64url(new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier))))
}

/**
 * 서버의 구글 시작 주소. back = 로그인 뒤 돌아올 곳 — 배포에선 경로(`/en/mypage`),
 * 개발 서버(localhost)에선 절대 주소(서버가 개발 환경에서만 허용)
 */
export function googleStartUrl(api: string, challenge: string, back: string): string {
  const q = new URLSearchParams({ platform: 'web', challenge, return: back })
  return `${api}/v1/auth/google/start?${q}`
}

/** 돌아온 주소의 `#ticket=…` / `#error=…`. 둘 다 없으면 null */
export function readAuthHash(hash: string): { ticket: string } | { error: string } | null {
  const q = new URLSearchParams(hash.replace(/^#/, ''))
  const ticket = q.get('ticket')
  if (ticket) return { ticket }
  const error = q.get('error')
  return error ? { error } : null
}

/** sessionStorage 키 — 구글에 다녀오는 동안 verifier를 둔다(탭을 닫으면 사라진다) */
export const VERIFIER_KEY = 'auth:verifier'
