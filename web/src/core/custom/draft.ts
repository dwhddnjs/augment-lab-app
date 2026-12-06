// 커스텀 화면의 상태와 규칙 (RN use-custom-draft.ts, iOS CustomDraft.swift). spec/custom.md §3. UI 없음.
// 뽑기가 없는 샌드박스라 라운드·리롤이 없다. 칼바람 풀 전체를 필터·정렬해 펼치고, 담은 것만 picked·items에 쌓는다.
// 값을 바꾸면 바뀐 배열은 매번 새 배열이다 — 화면(W-29d)은 호출 뒤 상태를 다시 읽는다(AramDraft와 같은 방식).
// 저장 호출·이동·저장 중 표시는 화면 몫. 여기는 savePayload로 저장할 수 있는지와 무엇을 저장할지만 정한다.
import type { GameData } from '../data/load.ts'
import type { Augment, AugmentRarity, Champion, Item } from '../data/models.ts'
import { ITEM_FILTERS, type ItemFilterKey } from '../items/filters.ts'
import type { NewBuild } from '../storage/builds.ts'
import { matchName } from '../text/hangul.ts'

/** 한 빌드에 담는 증강 수 — 최신 네이티브 값(spec·RN은 5) */
export const MAX_AUGMENTS = 6
export const MAX_ITEMS = 6

export type CustomSortKey = 'default' | 'name' | 'rarity'
/** 왼쪽 목록이 펼친 것 = 담기는 곳 */
export type PickTarget = 'augment' | 'item'
/** 화면이 이걸 보고 피드백을 고른다 */
export type AddResult = 'added' | 'duplicate' | 'full'

/** 티어순 정렬 기준 — 높은 등급이 위로 */
export const RARITY_RANK: Record<AugmentRarity, number> = { prismatic: 0, gold: 1, silver: 2 }

export class CustomDraft {
  /** 로케일이 바뀌면 화면이 새 데이터를 넣는다(목록·이름이 따라 바뀐다). 담은 것은 그대로 둔다 */
  data: GameData
  /** 패널의 "챔피언 변경" — 담은 것은 유지한다 */
  championId: string
  target: PickTarget = 'augment'
  /** null = 전체 희귀도 */
  tier: AugmentRarity | null = null
  /** null = 전체 (ItemFilterBar와 같다) */
  itemFilter: ItemFilterKey | null = null
  query = ''
  sort: CustomSortKey = 'default'
  picked: Augment[] = []
  items: Item[] = []

  constructor(data: GameData, championId: string) {
    this.data = data
    this.championId = championId
  }

  /** 데이터에 없는 id로 들어올 수 있어(딥링크·복원) undefined가 정상 상태다 */
  get champion(): Champion | undefined {
    return this.data.championsById.get(this.championId)
  }

  /** 증강 목록: 희귀도 && 이름 검색 → 정렬. 기본 정렬은 풀 순서 그대로 */
  get list(): Augment[] {
    const { tier, query, sort } = this
    const filtered = this.data.augmentPool.filter((a) => (!tier || a.rarity === tier) && matchName(a.name, query))
    if (sort === 'default') return filtered
    const byName = new Intl.Collator(this.data.locale).compare
    return filtered.sort((a, b) =>
      sort === 'name' ? byName(a.name, b.name) : RARITY_RANK[a.rarity] - RARITY_RANK[b.rarity] || byName(a.name, b.name),
    )
  }

  /** 아이템은 진열 순서가 곧 상점 순서라 sort를 태우지 않는다 */
  get itemList(): Item[] {
    const predicate = ITEM_FILTERS.find((f) => f.key === this.itemFilter)?.predicate
    return this.data.itemPool.filter((it) => (!predicate || predicate(it)) && matchName(it.name, this.query))
  }

  get pickedIds(): Set<string> {
    return new Set(this.picked.map((a) => a.id))
  }

  get itemIds(): Set<string> {
    return new Set(this.items.map((it) => it.id))
  }

  /** 지금 값 기준으로 뒤집는다. 검색어도 비운다 — 증강 검색어가 아이템 목록을 "결과 없음"으로 만든다 */
  toggleTarget(): void {
    this.target = this.target === 'augment' ? 'item' : 'augment'
    this.query = ''
  }

  /** 판정과 추가를 한 번에 한다 → 연타로 연달아 들어와도 중복·정원이 정확하다 */
  add(augment: Augment): AddResult {
    const r = append(this.picked, augment, MAX_AUGMENTS)
    if (r !== 'added') return r
    this.picked = [...this.picked, augment]
    return r
  }

  addItem(item: Item): AddResult {
    const r = append(this.items, item, MAX_ITEMS)
    if (r !== 'added') return r
    this.items = [...this.items, item]
    return r
  }

  remove(id: string): void {
    this.picked = this.picked.filter((a) => a.id !== id)
  }

  removeItem(id: string): void {
    this.items = this.items.filter((it) => it.id !== id)
  }

  /** 휴지통 = 선택 초기화. 증강·아이템을 함께 비운다 */
  clear(): void {
    this.picked = []
    this.items = []
  }

  /**
   * saveBuild에 그대로 넘길 값. null = 저장 불가(챔피언을 못 찾았거나 아무것도 안 담음) → 화면이 "저장할 내용이 없어요".
   * 저장 버튼에 비활성 상태가 없어서 여기서 막는다 — 안 막으면 되살릴 수 없는 빈 빌드가 목록 맨 위에 쌓인다.
   * 헤드라이너·transmutedIds 없음.
   */
  get savePayload(): NewBuild | null {
    if (!this.champion || (this.picked.length === 0 && this.items.length === 0)) return null
    return {
      mode: 'aram',
      custom: true,
      championId: this.championId,
      augmentIds: this.picked.map((a) => a.id),
      itemIds: this.items.map((it) => it.id),
    }
  }
}

function append(list: readonly { id: string }[], x: { id: string }, limit: number): AddResult {
  if (list.some((y) => y.id === x.id)) return 'duplicate'
  return list.length >= limit ? 'full' : 'added'
}
