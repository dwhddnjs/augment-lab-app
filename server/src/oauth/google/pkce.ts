// 구글 로그인의 순수 규칙 (spec/auth.md §3) — PKCE challenge, 웹 return 검증
import { createHash, timingSafeEqual } from 'node:crypto'

/** base64url(sha256(verifier)) — 클라이언트 challenge와 서버 PKCE 둘 다 */
export const challengeOf = (verifier: string) => createHash('sha256').update(verifier).digest('base64url')

/** 32바이트 sha256 → base64url 43자 */
export const isChallenge = (s: string) => /^[A-Za-z0-9_-]{43}$/.test(s)

/** 상수 시간 비교(길이가 다르면 false) */
export const sameString = (a: string, b: string) => {
  const x = Buffer.from(a)
  const y = Buffer.from(b)
  return x.length === y.length && timingSafeEqual(x, y)
}

/**
 * 웹 return → 로그인 뒤 돌아갈 절대 주소(뒤에 #ticket= 을 붙인다). 허용하지 않으면 null.
 * `/`로 시작하는 같은 사이트 경로만(`//`·`/\`·공백·`#` 금지). 개발 환경은 http://localhost:<포트>/… 도.
 */
export function resolveReturn(ret: string, webOrigin: string, dev: boolean): string | null {
  if (ret.length > 512 || /[\s#\\]/.test(ret)) return null
  if (/^\/(?!\/)/.test(ret)) return webOrigin + ret
  if (!dev || !/^http:\/\/localhost:\d+\//.test(ret)) return null
  const u = new URL(ret)
  return u.hostname === 'localhost' && !u.username && !u.password ? u.href : null
}
