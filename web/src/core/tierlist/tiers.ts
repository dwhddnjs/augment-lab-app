// 티어리스트 계산 (spec data.md §7, RN src/features/tierlist/tiers.ts·use-augment-groups.ts)
// tierlist.json은 이미 티어순(같은 티어 안은 승률순)이다. 여기서 다시 정렬하거나 티어를 매기지 않는다.
import type { GameData } from '../data/load.ts'
import type { Augment, AugmentRarity, Tier, TierlistFile, TierRow } from '../data/models.ts'

export const TIERS: readonly Tier[] = ['S', 'A', 'B', 'C', 'D']

/** 티어표 격자 열 수 */
export const COLUMNS = 2

/** 증강 소스 티어(1~4) → 표시 등급 */
export const augTierOf = (tier: number): Tier => TIERS[tier - 1] ?? 'D'

/** 승률·픽률 표시. JS toFixed라 0.1225 → "12.3%"(앱의 jsToFixed가 흉내 내는 동작) */
export const pct = (n: number): string => `${(n * 100).toFixed(1)}%`

/** 출처 문구의 {patch}·{date}를 채운다(각각 처음 한 번만 — RN String.replace 그대로) */
export const formatSource = (text: string, file: Pick<TierlistFile, 'patch' | 'date'>): string =>
  text.replace('{patch}', () => file.patch).replace('{date}', () => file.date)

export const findTierRow = (rows: TierRow[], key: string): TierRow | undefined => rows.find((r) => r.key === key)

export interface TierSection {
  tier: Tier
  /** COLUMNS개씩 묶은 행 */
  rows: TierRow[][]
}

/** 티어별 격자. 검색(match)은 챔피언을 숨기기만 하고 티어는 그대로, 빈 티어는 뺀다 */
export function tierSections(rows: TierRow[], match?: (row: TierRow) => boolean): TierSection[] {
  return TIERS.map((tier) => {
    const slice = rows.filter((r) => r.tier === tier && (!match || match(r)))
    const grid: TierRow[][] = []
    for (let j = 0; j < slice.length; j += COLUMNS) grid.push(slice.slice(j, j + COLUMNS))
    return { tier, rows: grid }
  }).filter((s) => s.rows.length > 0)
}

export interface TierAugment {
  augment: Augment
  /** 소스 티어(1~4) — 표시는 augTierOf */
  tier: number
  /** 이 챔피언에서의 증강 승률(0~1) */
  winRate: number
}

export interface AugmentGroup {
  rarity: AugmentRarity
  list: TierAugment[]
}

const RARITIES: readonly AugmentRarity[] = ['prismatic', 'gold', 'silver']

/**
 * 챔피언 행의 추천 증강을 칼바람 풀과 이어 희귀도별로 묶는다(빈 그룹은 뺀다).
 * 풀 밖 증강은 버린다. 그룹 안은 소스 티어 오름차순 — Array.sort가 안정 정렬이라 같은 티어 안 승률순이 남는다.
 */
export function augmentGroups(row: TierRow | undefined, d: Pick<GameData, 'tierlist' | 'augmentPool'>): AugmentGroup[] {
  const pool = new Map(d.augmentPool.map((a) => [a.id, a]))
  const entries = (row?.augments ?? []).flatMap(([i, win, tier]) => {
    const augment = pool.get(d.tierlist.augIds[i]!)
    return augment ? [{ augment, tier, winRate: win / 10000 }] : []
  })
  return RARITIES.map((rarity) => ({
    rarity,
    list: entries.filter((e) => e.augment.rarity === rarity).sort((a, b) => a.tier - b.tier),
  })).filter((g) => g.list.length > 0)
}
