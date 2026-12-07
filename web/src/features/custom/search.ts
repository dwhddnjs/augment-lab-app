// /draft/custom 검색 파라미터 — 방어 파싱(모르는 챔피언 id는 화면이 "챔피언 없음"으로 다룬다).
export type CustomSearch = { champion?: string }

export function parseCustomSearch(raw: Record<string, unknown>): CustomSearch {
  return typeof raw.champion === 'string' && raw.champion ? { champion: raw.champion } : {}
}
