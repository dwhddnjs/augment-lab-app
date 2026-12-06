// 저장된 빌드 모델·정리 규칙(storage.md §2, RN build-storage.ts). IO 없음 — 저장소는 infra/storage/build-store.ts.
import { parseBuildHeadliner, type BuildHeadliner } from '../data/models.ts'

export const BUILDS_KEY = 'builds:v1'

/** 칼바람만 남았다. 아레나는 버리고 클래식은 칼바람으로 살린다 */
export type GameMode = 'aram'
const GAME_MODES: readonly unknown[] = ['aram'] satisfies GameMode[]

export interface SavedBuild {
  id: string
  mode: GameMode
  championId: string
  /** 얻은 증강 id. 전환 증강 자체는 빠지고 그걸로 얻은 증강이 들어간다 */
  augmentIds: string[]
  /** augmentIds 중 전환 증강으로 얻은 것. 도입 전 빌드·커스텀 빌드엔 없다 */
  transmutedIds?: string[]
  /** 0–6개 */
  itemIds: string[]
  headliner?: BuildHeadliner
  custom?: true
  /** ISO 8601 */
  createdAt: string
}

/** 저장할 때 호출부가 넘기는 값 — id·createdAt은 저장소가 붙인다 */
export type NewBuild = Omit<SavedBuild, 'id' | 'createdAt'>

/**
 * 저장 원문 → 빌드 목록. 항목 단위로 거르고 목록 전체를 버리지 않는다(하나가 깨져도 나머지는 산다).
 * 모르는 필드는 펼쳐서 보존한다. 값이 없는 선택 필드는 키째 뺀다(앱과 같은 바이트로 다시 쓰이게).
 */
export function parseBuilds(raw: string | null | undefined): SavedBuild[] {
  let parsed: unknown
  try {
    parsed = raw ? JSON.parse(raw) : []
  } catch {
    return []
  }
  if (!Array.isArray(parsed)) return []
  return parsed.flatMap((b): SavedBuild[] => {
    if (!b || typeof b !== 'object') return []
    const build: Record<string, unknown> = {
      ...b,
      mode: !b.mode || b.mode === 'classic' ? 'aram' : b.mode,
      headliner: parseBuildHeadliner(b.headliner),
      custom: b.custom === true ? true : undefined,
      transmutedIds: Array.isArray(b.transmutedIds) ? b.transmutedIds.filter((id: unknown) => typeof id === 'string') : undefined,
    }
    for (const k of ['headliner', 'custom', 'transmutedIds']) if (build[k] === undefined) delete build[k]
    const ok =
      GAME_MODES.includes(build.mode) &&
      typeof build.id === 'string' &&
      typeof build.championId === 'string' &&
      typeof build.createdAt === 'string' &&
      Array.isArray(build.augmentIds) &&
      Array.isArray(build.itemIds)
    return ok ? [build as unknown as SavedBuild] : []
  })
}

/** createdAt 문자열 내림차순(최신이 앞). RN localeCompare와 같은 결과 — ISO 문자열이라 코드 단위 비교로 충분 */
export const sortBuildsDesc = (builds: readonly SavedBuild[]): SavedBuild[] =>
  [...builds].sort((a, b) => (a.createdAt < b.createdAt ? 1 : a.createdAt > b.createdAt ? -1 : 0))

/** `mf3k2x1a-4h7k2p` — 시각(36진) + 난수 6자 */
export const generateBuildId = (now = Date.now(), random = Math.random) =>
  `${now.toString(36)}-${random().toString(36).slice(2, 8)}`
