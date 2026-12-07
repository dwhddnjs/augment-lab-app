// 증강 도감 순수 로직 — 목록 정렬·거르기, 증강 → 잘 맞는 챔피언(티어리스트 추천 순)
import type { GameData } from '../../core/data/load.ts'
import type { Locale } from '../../core/data/locale.ts'
import type { Augment, AugmentRarity, Champion, Tier } from '../../core/data/models.ts'
import { matchName } from '../../core/text/hangul.ts'
import { augTierOf } from '../../core/tierlist/tiers.ts'

export type RarityFilter = 'all' | AugmentRarity
const RARITY_ORDER: Record<AugmentRarity, number> = { prismatic: 0, gold: 1, silver: 2 }

/** 프리즘 → 골드 → 실버, 같은 희귀도 안은 이름순 */
export const sortAugments = (pool: readonly Augment[], locale: Locale): Augment[] =>
  [...pool].sort((a, b) => RARITY_ORDER[a.rarity] - RARITY_ORDER[b.rarity] || a.name.localeCompare(b.name, locale))

export const filterAugments = (list: readonly Augment[], rarity: RarityFilter, query: string): Augment[] =>
  list.filter((a) => (rarity === 'all' || a.rarity === rarity) && matchName(a.name, query))

export interface ChampionFit {
  champion: Champion
  /** 이 챔피언에게서 이 증강의 티어 */
  tier: Tier
  /** 이 챔피언에게서 이 증강의 승률(0–1) */
  winRate: number
}

/** 이 증강을 추천 목록에 둔 챔피언들 — 증강 티어 오름차순, 같은 티어는 승률 높은 순 */
export function championFits(augmentId: string, d: Pick<GameData, 'tierlist' | 'championsByKey'>): ChampionFit[] {
  const index = d.tierlist.augIds.indexOf(augmentId)
  if (index < 0) return []
  return d.tierlist.aram
    .flatMap((row) => {
      const entry = row.augments.find(([i]) => i === index)
      const champion = d.championsByKey.get(row.key)
      return entry && champion ? [{ champion, source: entry[2], winRate: entry[1] / 10000 }] : []
    })
    .sort((a, b) => a.source - b.source || b.winRate - a.winRate)
    .map(({ champion, source, winRate }) => ({ champion, tier: augTierOf(source), winRate }))
}
