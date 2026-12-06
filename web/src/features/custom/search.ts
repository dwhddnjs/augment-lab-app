// 스텁(W-29d가 채운다): /draft/custom 검색 파라미터.
export type CustomSearch = { champion?: string }

export function parseCustomSearch(raw: Record<string, unknown>): CustomSearch {
  return typeof raw.champion === 'string' && raw.champion ? { champion: raw.champion } : {}
}
