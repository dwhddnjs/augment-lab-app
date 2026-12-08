// 세션 토큰 — 원문은 클라이언트만 갖고, DB에는 sha256(토큰 + pepper)만 (spec/auth.md §1)
import { createHash, randomBytes } from 'node:crypto'

export const SESSION_TTL_MS = 90 * 24 * 60 * 60 * 1000
export const TOUCH_EVERY_MS = 24 * 60 * 60 * 1000

/** 32바이트 난수 → base64url 43자 */
export const newToken = () => randomBytes(32).toString('base64url')

export const hashToken = (token: string, pepper: string) =>
  createHash('sha256').update(token + pepper).digest('hex')

/** 마지막 연장에서 하루가 지났으면 last_used_at·expires_at을 다시 쓴다(요청마다 쓰지 않게) */
export const shouldTouch = (lastUsedAt: Date, now: Date) => now.getTime() - lastUsedAt.getTime() >= TOUCH_EVERY_MS
