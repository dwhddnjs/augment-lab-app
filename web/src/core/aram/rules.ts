// 칼바람 희귀도·뽑기·전환 규칙 (RN aram/rarity-odds.ts·transmute.ts, iOS AramRules, Android AramRules.kt). spec/aram.md §2.2–2.3.
// 난수는 `random: () => number`([0,1))로 주입한다 — 앱은 Math.random, 시드가 필요하면 seededRandom(seed).
import { sampleDistinct } from '../data/arrays.ts'
import type { Augment, AugmentRarity } from '../data/models.ts'

export type RarityOdds = readonly (readonly [AugmentRarity, number])[]

export const RARITY_ODDS: RarityOdds = [
  ['silver', 0.3],
  ['gold', 0.3],
  ['prismatic', 0.4],
]
/** 커맨드 라인은 실버·골드만. 프리즘은 해킹 리롤로만 얻는다 */
export const COMMAND_LINE_ODDS: RarityOdds = [
  ['silver', 0.5],
  ['gold', 0.5],
]

/** 판도라의 상자 — 지금까지 얻은 증강을 같은 개수의 서로 다른 프리즘으로 모두 바꾼다 */
export const PANDORA_ID = 'pandora-s-box'
/** 전환 증강: 고르면 자신은 빌드에 들어가지 않고 효과만 낸다. rarity null = 등급 무관 */
const GRANTS: Readonly<Record<string, { rarity: AugmentRarity | null; count: number }>> = {
  'transmute-gold': { rarity: 'gold', count: 1 },
  'transmute-prismatic': { rarity: 'prismatic', count: 1 },
  'transmute-chaos': { rarity: null, count: 2 },
}
export const TRANSMUTE_IDS: ReadonlySet<string> = new Set([...Object.keys(GRANTS), PANDORA_ID])

/** 라운드 하나의 희귀도. 그 라운드의 모든 카드가 같은 색이다 */
export function rollRarity(table: RarityOdds = RARITY_ODDS, random: () => number = Math.random): AugmentRarity {
  let r = random()
  for (const [rarity, odds] of table) {
    if (r < odds) return rarity
    r -= odds
  }
  return table[table.length - 1]![0] // 부동소수점 오차로 맨 끝에 닿을 때만
}

/** 한 등급에서 count개. 그 등급이 모자라면 나머지는 등급 무관으로 채운다(라운드가 비지 않게) */
export function drawOfRarity(
  pool: readonly Augment[],
  rarity: AugmentRarity,
  count: number,
  random: () => number = Math.random,
): Augment[] {
  const used = new Set<string>()
  const result = sampleDistinct(
    pool.filter((a) => a.rarity === rarity),
    count,
    used,
    random,
  )
  if (result.length < count) result.push(...sampleDistinct(pool, count - result.length, used, random))
  return result
}

/** 카드로 뽑을 수 있는 증강. exclude를 빼고, 아직 아무것도 안 골랐으면 판도라도 뺀다(고르는 순간 빈 픽) */
export function cardPool(all: readonly Augment[], exclude: Iterable<string>, picked: readonly Augment[]): Augment[] {
  const out = new Set(exclude)
  if (picked.length === 0) out.add(PANDORA_ID)
  return all.filter((a) => !out.has(a.id))
}

/**
 * 고른 카드를 빌드에 반영한다. 일반 증강은 그대로, 전환 증강은 자신 대신 얻은 증강이,
 * 판도라는 지금까지 얻은 수만큼의 프리즘이 빌드를 통째로 대신한다. 전환끼리는 서로를 주지 않는다.
 * exclude = 새로 얻을 수 없는 id(이미 얻은 것·이번 라운드 카드). granted는 호출측이 taken에 넣는다.
 * 원본 객체는 바꾸지 않는다(받은 증강은 복사본에 transmuted: true).
 */
export function applyPick(
  chosen: Augment,
  picked: readonly Augment[],
  all: readonly Augment[],
  exclude: ReadonlySet<string>,
  random: () => number = Math.random,
): { picked: Augment[]; granted: Augment[] } {
  const isPandora = chosen.id === PANDORA_ID
  const grant = GRANTS[chosen.id]
  if (!grant && !isPandora) return { picked: [...picked, chosen], granted: [] }

  const pool = all.filter((a) => !exclude.has(a.id) && !TRANSMUTE_IDS.has(a.id))
  const granted = isPandora
    ? drawOfRarity(pool, 'prismatic', picked.length, random)
    : grant!.rarity
      ? drawOfRarity(pool, grant!.rarity, grant!.count, random)
      : sampleDistinct(pool, grant!.count, new Set(), random)
  const marked = granted.map((a) => ({ ...a, transmuted: true }))
  return { picked: isPandora ? marked : [...picked, ...marked], granted }
}
