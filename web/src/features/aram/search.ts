// /draft/aram 검색 파라미터(spec aram.md §1). 모르는 헤드라이너는 버린다(무작위로 시작). 챔피언은 데이터가 있어야 검증되므로 화면(screen/)이 본다.
import { isHeadlinerId } from '../../core/headliners/rules.ts'

export type AramSearch = { champion?: string; headliner?: string; seed?: number }

export function parseAramSearch(raw: Record<string, unknown>): AramSearch {
  const out: AramSearch = {}
  if (typeof raw.champion === 'string' && raw.champion) out.champion = raw.champion
  if (typeof raw.headliner === 'string' && isHeadlinerId(raw.headliner)) out.headliner = raw.headliner
  const seed = Number(raw.seed)
  if (raw.seed !== undefined && raw.seed !== '' && Number.isSafeInteger(seed)) out.seed = seed
  return out
}
