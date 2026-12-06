// 칼바람 드래프트 상태 머신 (RN useAram, iOS AramDraft, Android AramDraft.kt). spec/aram.md §2. UI 없음.
// 값을 바꾸는 건 reroll·pick·pickSkill뿐이고, 바뀐 필드는 매번 새 배열이다 — 화면(W-25b)은 호출 뒤 상태를 다시 읽는다.
import type { Augment, SkillKey } from '../data/models.ts'
import {
  cardsFor,
  type HeadlinerId,
  nextRarity,
  rerollSlotSticker,
  rollHeadliner,
  rollRoundStickers,
  roundsFor,
  type StickerId,
} from '../headliners/rules.ts'
import { applyPick, cardPool, COMMAND_LINE_ODDS, drawOfRarity, RARITY_ODDS, rollRarity } from './rules.ts'

/** 이번 판 헤드라이너로 얻은 것. 모양이 BuildHeadliner와 같아 그대로 저장·아이템 선택에 넘긴다 */
export interface HeadlinerProgress {
  id: HeadlinerId
  skills: SkillKey[]
  stickers: StickerId[]
}

/** 픽 한 번의 결과. done이면 화면이 picked·progress로 아이템 선택에 넘어간다 */
export interface AramPickResult {
  picked: Augment[]
  progress: HeadlinerProgress
  done: boolean
}

export class AramDraft {
  /** 헤드라이너로 얻은 것. 마지막 스킬 선택은 넣지 않는다(pickSkill 참고) */
  progress: HeadlinerProgress
  round = 0
  currentCards: Augment[] = []
  /** 빌드에 남는 증강 */
  picked: Augment[] = []
  /** 이번 판에 고르거나 얻은 id 전부 — 빌드에서 빠진 것(전환 카드, 판도라로 바뀐 증강)도 다시 카드로 나오지 않게 */
  taken: ReadonlySet<string> = new Set()
  /** 슬롯마다 이번 라운드 리롤을 썼는지 */
  rerolled: boolean[] = []
  /** HEARTSTEEL 슬롯 스티커(그 밖의 헤드라이너는 전부 null) */
  slotStickers: (StickerId | null)[] = []
  private hackUsed = false

  /**
   * @param pool 뽑기 풀(GameData.augmentPool)
   * @param headliner 주지 않으면 판마다 무작위
   */
  constructor(
    readonly pool: readonly Augment[],
    headliner?: HeadlinerId,
    private readonly random: () => number = Math.random,
  ) {
    this.progress = { id: headliner ?? rollHeadliner(random), skills: [], stickers: [] }
    this.startRound()
  }

  get rounds(): number {
    return roundsFor(this.progress.id)
  }
  get cardCount(): number {
    return cardsFor(this.progress.id)
  }

  /** 펜타킬은 1라운드 전(Q/W/E)과 마지막 라운드 뒤(남은 키)에 스킬을 고른다 */
  get needsSkillPick(): boolean {
    const { id, skills } = this.progress
    return id === 'pentakill' && (skills.length === 0 || (this.round >= this.rounds && skills.length === 1))
  }

  /** 커맨드 라인: 라운드 첫 리롤이 해킹(한 등급 상승)이다 */
  get hacked(): boolean {
    return this.progress.id === 'command-line' && !this.hackUsed
  }

  /** 슬롯 카드를 바꾼다. 라운드당 슬롯마다 1회, 희귀도 유지(해킹이면 한 단계 위). 못 바꾸면 null */
  reroll(idx: number): Augment | null {
    if (this.rerolled[idx]) return null
    // 리롤하는 카드 자신도 뺀다 — 같은 카드가 다시 나오면 기회만 쓰고 끝난다.
    const candidates = cardPool(this.pool, [...this.taken, ...this.currentCards.map((a) => a.id)], this.picked)
    const card = this.currentCards[idx]!
    const rarity = (this.hacked ? nextRarity(card.rarity) : null) ?? card.rarity
    const replacement = drawOfRarity(candidates, rarity, 1, this.random)[0]
    if (!replacement) return null

    this.currentCards = this.currentCards.with(idx, replacement)
    this.rerolled = this.rerolled.with(idx, true)
    this.hackUsed = true
    // 스티커는 슬롯에 붙어 있어 그대로다. 빈칸만 리롤로 멤버가 붙기도 한다.
    if (this.progress.id === 'heartsteel') this.slotStickers = rerollSlotSticker(this.slotStickers, idx, this.random)
    return replacement
  }

  /** 슬롯 카드를 고른다. 마지막 라운드면 done(펜타킬은 스킬을 하나 더 골라야 끝난다) */
  pick(idx: number): AramPickResult {
    const chosen = this.currentCards[idx]!
    const exclude = new Set([...this.taken, ...this.currentCards.map((a) => a.id)])
    const { picked, granted } = applyPick(chosen, this.picked, this.pool, exclude, this.random)
    this.taken = new Set([...this.taken, chosen.id, ...granted.map((a) => a.id)])
    this.picked = picked
    const sticker = this.slotStickers[idx]
    if (sticker) this.progress = { ...this.progress, stickers: [...this.progress.stickers, sticker] }
    this.round += 1
    if (this.round < this.rounds) this.startRound()
    return { picked, progress: this.progress, done: this.round >= this.rounds && this.progress.id !== 'pentakill' }
  }

  /**
   * 펜타킬 스킬. 두 번째 선택이면 done — 그 선택은 상태에 넣지 않는다(넣으면 needsSkillPick이 꺼져
   * 화면을 떠나는 사이에 카드가 다시 뜬다). 저장할 스킬은 결과의 progress에 있다.
   */
  pickSkill(skill: SkillKey): AramPickResult {
    const next = { ...this.progress, skills: [...this.progress.skills, skill] }
    const done = next.skills.length >= 2
    if (!done) this.progress = next
    return { picked: this.picked, progress: next, done }
  }

  private startRound(): void {
    const odds = this.progress.id === 'command-line' ? COMMAND_LINE_ODDS : RARITY_ODDS
    const rarity = rollRarity(odds, this.random)
    this.currentCards = drawOfRarity(cardPool(this.pool, this.taken, this.picked), rarity, this.cardCount, this.random)
    this.rerolled = Array(this.cardCount).fill(false)
    this.hackUsed = false
    this.slotStickers = this.progress.id === 'heartsteel' ? rollRoundStickers(this.random) : Array(this.cardCount).fill(null)
  }
}
