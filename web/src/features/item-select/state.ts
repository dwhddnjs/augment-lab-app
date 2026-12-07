// 아이템 선택 상태 — 진입 history state 방어 파싱·담기 토글·저장 값 (spec item-select.md §1·§4, RN use-item-select.ts)
import { MAX_ITEMS } from '../../core/custom/draft.ts'
import { parseBuildHeadliner, type BuildHeadliner } from '../../core/data/models.ts'
import type { NewBuild } from '../../core/storage/builds.ts'

export type ItemSelectInput = {
  /** 모르면 '' */
  championId: string
  augmentIds: string[]
  /** augmentIds 중 전환 증강으로 얻은 것 */
  transmutedIds: string[]
  headliner?: BuildHeadliner
}

const strings = (v: unknown): string[] => (Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string') : [])

/** history state는 새로고침·직접 진입·남이 만든 값으로 깨질 수 있다 → 깨진 배열은 [], 헤드라이너는 없음 */
export function parseItemsState(raw: unknown): ItemSelectInput {
  const s = raw && typeof raw === 'object' ? (raw as Record<string, unknown>) : {}
  const augmentIds = strings(s.picked)
  return {
    championId: typeof s.champion === 'string' ? s.champion : '',
    augmentIds,
    transmutedIds: strings(s.transmuted).filter((id) => augmentIds.includes(id)),
    headliner: parseBuildHeadliner(s.headliner),
  }
}

/** 담겨 있으면 빼고, 아니면 6개 미만일 때만 담는다 */
export function toggleItem(ids: readonly string[], id: string): string[] {
  if (ids.includes(id)) return ids.filter((x) => x !== id)
  return ids.length < MAX_ITEMS ? [...ids, id] : [...ids]
}

/** 아이템 0개도 저장한다 */
export const buildPayload = (input: ItemSelectInput, itemIds: string[]): NewBuild => ({
  mode: 'aram',
  championId: input.championId,
  augmentIds: input.augmentIds,
  transmutedIds: input.transmutedIds,
  itemIds,
  headliner: input.headliner,
})
