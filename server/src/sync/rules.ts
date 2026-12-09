// 빌드 동기화 순수 규칙 (spec/sync.md §2) — DB 없이 단위 테스트한다
import { z } from 'zod'

export const MAX_BUILD_BYTES = 8 * 1024
export const MAX_ALIVE_BUILDS = 2000

export const SyncRequest = z.object({
  cursor: z.number().int().min(0),
  puts: z.array(z.unknown()).max(200),
  dels: z.array(z.string()).max(2000),
})
export type SyncRequest = z.infer<typeof SyncRequest>

export type RejectCode = 'invalid' | 'too_large' | 'limit'
export type Rejected = { id: string; code: RejectCode }
export type Change = { id: string; build: unknown } | { id: string; deleted: true }
export type SyncResponse = { cursor: number; changes: Change[]; rejected: Rejected[]; reset: boolean }

/** put 하나 검사 — 통과하면 {id, payload}(받은 JSON 그대로), 아니면 거부 코드. id가 문자열이 아니면 거부 목록에도 못 싣는다(id: null) */
export function checkPut(put: unknown): { id: string; payload: Record<string, unknown> } | { id: string | null; code: RejectCode } {
  if (typeof put !== 'object' || put === null || Array.isArray(put)) return { id: null, code: 'invalid' }
  const b = put as Record<string, unknown>
  const id = typeof b.id === 'string' ? b.id : null
  if (id === null || id.length < 1 || id.length > 64 || typeof b.createdAt !== 'string') return { id, code: 'invalid' }
  if (Buffer.byteLength(JSON.stringify(b), 'utf8') > MAX_BUILD_BYTES) return { id, code: 'too_large' }
  return { id, payload: b }
}
