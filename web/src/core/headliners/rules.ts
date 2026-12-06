// 헤드라이너 규칙 (RN src/features/headliners/rules.ts, iOS HeadlinerRules, Android HeadlinerRules.kt). spec/aram.md §2.1.
// 난수는 `random: () => number`([0,1))로 주입한다 — 앱은 Math.random, 시드가 필요하면 seededRandom(seed).
// 난수를 부르는 순서는 RN·네이티브와 같다(빈칸 위치 → 멤버, 멤버가 붙은 칸의 리롤은 확률을 부르지 않는다).
import type { AugmentRarity, SkillKey } from '../data/models.ts'

/** 칼바람 라운드 수. kda·worlds는 이 뒤에 보너스 선택이 한 번 더 있다(roundsFor) */
export const ARAM_ROUNDS = 4

export const HEADLINER_IDS = [
  'kda',
  'pentakill',
  'heartsteel',
  'true-damage',
  'disco',
  'cafe-cuties',
  'bees',
  'command-line',
  'worlds',
  'arcade',
  'debonair',
  'la-ilusion',
  'maestro',
] as const
export type HeadlinerId = (typeof HEADLINER_IDS)[number]

/** 드래프트 흐름을 바꾸는 헤드라이너 — 홈 시작 카드가 앞에 세운다. 나머지는 설명만 있다 */
export const DRAFT_EVENT_IDS: readonly HeadlinerId[] = ['kda', 'pentakill', 'heartsteel', 'command-line', 'worlds', 'maestro']

/** 4라운드 뒤 보너스 증강을 한 번 더 고르는 헤드라이너(K/DA 포토카드, 열혈 팬 21레벨 보상) */
const BONUS_ROUND_IDS: readonly string[] = ['kda', 'worlds']

export const STICKER_IDS = ['aphelios', 'ezreal', 'kayn', 'ksante', 'sett', 'yone'] as const
export type StickerId = (typeof STICKER_IDS)[number]

const ANVILS_PER_APHELIOS = 2

/** 리롤한 빈 칸에 멤버가 붙을 확률. ponytail: 공개값이 없다 — RN과 같이 플레이 경험으로 정한 50%. 실측이 생기면 바꾼다 */
const REROLL_STICKER_CHANCE = 0.5

const pick = <T>(list: readonly T[], random: () => number): T => list[Math.floor(random() * list.length)] as T

export const isHeadlinerId = (id: unknown): id is HeadlinerId => HEADLINER_IDS.includes(id as HeadlinerId)

export const rollHeadliner = (random: () => number = Math.random): HeadlinerId => pick(HEADLINER_IDS, random)

/** 라운드마다 펼치는 증강 카드 수. maestro만 4장(모르는 id는 3) */
export const cardsFor = (id: string): number => (id === 'maestro' ? 4 : 3)

/** kda·worlds는 보너스 픽으로 5라운드(모르는 id는 4) */
export const roundsFor = (id: string): number => (BONUS_ROUND_IDS.includes(id) ? ARAM_ROUNDS + 1 : ARAM_ROUNDS)

/** 해킹 새로고침이 올려 줄 등급. 프리즘은 위가 없어 null */
export function nextRarity(rarity: AugmentRarity): AugmentRarity | null {
  if (rarity === 'silver') return 'gold'
  if (rarity === 'gold') return 'prismatic'
  return null
}

/** 펜타킬 스킬 카드 — 처음엔 Q/W/E, 그다음엔 고른 것을 빼고 R을 더한다 */
export function skillChoices(chosen: readonly SkillKey[]): SkillKey[] {
  if (chosen.length === 0) return ['q', 'w', 'e']
  return (['q', 'w', 'e', 'r'] as const).filter((key) => !chosen.includes(key))
}

/** HEARTSTEEL: 3칸 중 무작위 두 칸에 서로 다른 멤버, 한 칸은 빈칸 */
export function rollRoundStickers(random: () => number = Math.random): (StickerId | null)[] {
  const members: StickerId[] = [...STICKER_IDS]
  const empty = Math.floor(random() * 3)
  return [0, 1, 2].map((i) => (i === empty ? null : (members.splice(Math.floor(random() * members.length), 1)[0] as StickerId)))
}

/** idx 칸을 리롤한 뒤의 스티커. 멤버가 붙은 칸은 그대로, 빈 칸은 50% 확률로 다른 칸에 없는 멤버를 받는다 */
export function rerollSlotSticker(
  stickers: readonly (StickerId | null)[],
  idx: number,
  random: () => number = Math.random,
): (StickerId | null)[] {
  if (stickers[idx] || random() >= REROLL_STICKER_CHANCE) return [...stickers]
  const next = [...stickers]
  next[idx] = pick(
    STICKER_IDS.filter((id) => !stickers.includes(id)),
    random,
  )
  return next
}

/** 저장된 스티커(모르는 값 포함) 중 aphelios 1개당 모루 2개 */
export const anvilCount = (stickers: readonly string[]): number =>
  stickers.filter((id) => id === 'aphelios').length * ANVILS_PER_APHELIOS

/**
 * 시드 고정 난수 [0,1) — iOS 테스트의 SplitMix64와 같은 64비트 수열을 내고 위 53비트를 쓴다.
 * 드래프트 `?seed=`와 테스트가 쓴다.
 */
export function seededRandom(seed: number | bigint): () => number {
  const M = (1n << 64n) - 1n
  let state = BigInt(seed) & M
  return () => {
    state = (state + 0x9e3779b97f4a7c15n) & M
    let z = state
    z = ((z ^ (z >> 30n)) * 0xbf58476d1ce4e5b9n) & M
    z = ((z ^ (z >> 27n)) * 0x94d049bb133111ebn) & M
    z ^= z >> 31n
    return Number(z >> 11n) / 2 ** 53
  }
}
