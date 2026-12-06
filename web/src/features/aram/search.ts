// 스텁(W-25b가 채운다): /draft/aram 검색 파라미터. 모르는 챔피언·헤드라이너 검증은 W-25b가 데이터로 더한다.
export type AramSearch = { champion?: string; headliner?: string; seed?: number }

export function parseAramSearch(raw: Record<string, unknown>): AramSearch {
  const out: AramSearch = {}
  if (typeof raw.champion === 'string' && raw.champion) out.champion = raw.champion
  if (typeof raw.headliner === 'string' && raw.headliner) out.headliner = raw.headliner
  const seed = Number(raw.seed)
  if (raw.seed !== undefined && Number.isSafeInteger(seed)) out.seed = seed
  return out
}
