// data/*.json 모델 타입 (spec data.md §1, RN src/features/*/types.ts). 원본 JSON 형태 그대로다.
import type { Locale } from './locale.ts'

export type AugmentRarity = 'silver' | 'gold' | 'prismatic'
/** 증강이 실제로 등장하는 모드. 칼바람(aram)만 남았다 */
export type AugmentMode = 'aram'

export interface Augment {
  id: string
  name: string
  description: string
  rarity: AugmentRarity
  /** CDragon 상대 경로("/lol-game-data/assets/…_small.png") — cdn.ts의 augmentImageUrls로 바꾼다 */
  iconPath: string
  /** 원본 CDN에 없는 아이콘의 발행 주소(…/data/v1/img/…). 있으면 이미지 체인 맨 앞(data-release.md §1) */
  iconUrl?: string
  /** CDragon augmentNameId. 빈 값이 하나 있다(one-trick) */
  augmentNameId?: string
  /** 빈 배열이면 어느 풀에도 없다(옛 빌드 조회용으로만 남김) */
  modes: AugmentMode[]
  /** 전환 증강으로 얻었다 — 드래프트 결과에만 붙는다(JSON엔 없다) */
  transmuted?: boolean
}

export interface ChampionStats {
  hp: number
  hpperlevel: number
  mp: number
  mpperlevel: number
  movespeed: number
  armor: number
  armorperlevel: number
  spellblock: number
  spellblockperlevel: number
  attackrange: number
  hpregen: number
  hpregenperlevel: number
  mpregen: number
  mpregenperlevel: number
  crit: number
  critperlevel: number
  attackdamage: number
  attackdamageperlevel: number
  attackspeedperlevel: number
  attackspeed: number
}

export interface Champion {
  id: string
  /** 숫자 문자열 — TierRow.key와 잇는다 */
  key: string
  name: string
  title: string
  blurb: string
  tags: string[]
  stats: ChampionStats
  /** DDragon 이미지 파일 키(예: "Aatrox.png") */
  imageKey: string
}

export interface ChampionSpell {
  name: string
  /** DDragon img/spell 파일 키 */
  image: string
}

export type SkillKey = 'q' | 'w' | 'e' | 'r'
export const SKILL_KEYS: readonly SkillKey[] = ['q', 'w', 'e', 'r']
export type ChampionSpells = Record<SkillKey, ChampionSpell>

/** 정규화된 아이템 스탯. Flat 키는 절대값, 비율 키는 0.4 = 40%. 키 순서는 JSON 원문 순서 그대로다 */
export interface ItemStats {
  hp?: number
  mp?: number
  attackdamage?: number
  abilitypower?: number
  armor?: number
  spellblock?: number
  abilityhaste?: number
  lethality?: number
  magicpenFlat?: number
  movespeedFlat?: number
  adaptive?: number
  attackspeed?: number
  movespeedPercent?: number
  hpregen?: number
  mpregen?: number
  crit?: number
  critdamage?: number
  armorpen?: number
  magicpenPercent?: number
  lifesteal?: number
  omnivamp?: number
  tenacity?: number
  healshield?: number
}

export interface Item {
  id: string
  name: string
  /** 리치 텍스트 마크업 */
  description: string
  plaintext: string
  gold: { base: number; total: number; sell: number; purchasable: boolean }
  tags: string[]
  stats: ItemStats
  /** DDragon 이미지 파일 키(예: "1001.png") */
  imageKey: string
}

/** headliners.{ko,en}.json. 헤드라이너·스티커 ID 목록은 W-12a(core/headliners)가 정한다 */
export interface HeadlinerTexts {
  headliners: Record<string, { name: string; description: string }>
  stickers: Record<string, { name: string; full: string }>
  skills: Record<SkillKey, string>
  /** {spell} 자리에 스킬 이름. [e]·[s]·[h]·[b] 표기는 색으로 그린다(core/text/marked.ts) */
  skillTitle: string
  skillBonus: string
  skillBonusShort: string
  /** {n} 자리에 개수 */
  anvils: string
}

export type Tier = 'S' | 'A' | 'B' | 'C' | 'D'
/** [augIds 인덱스, 승률×10000, 소스 티어 1–4] */
export type AugEntry = [number, number, number]

export interface TierRow {
  /** Champion.key(숫자 문자열). Champion.id가 아니다 */
  key: string
  /** 승률 */
  score: number
  /** 픽률 */
  sub: number
  tier: Tier
  augments: AugEntry[]
  build: string[]
  situational: string[]
  /** 0개 또는 2개. tierlist.spellIcons 키 */
  spells: number[]
  spellPick: number
}

/** tierlist.json — aram은 이미 티어순이다. 다시 정렬하지 않는다 */
export interface TierlistFile {
  patch: string
  date: string
  generatedAt: string
  augIds: string[]
  spellIcons: Record<string, string>
  aram: TierRow[]
}

export interface TierItem {
  id: string
  name: string
  iconPath: string
}

export interface VersionInfo {
  ddragonVersion: string
  patch: string
  generatedAt: string
}

const TRANSMUTED: Record<Locale, string> = { ko: '전환: ', en: 'Transmute: ' }

/** 증강 표시 이름. 전환으로 얻은 증강은 앞에 "전환: " / "Transmute: " (RN useAugmentName) */
export const augmentDisplayName = (aug: Augment, locale: Locale): string =>
  aug.transmuted ? TRANSMUTED[locale] + aug.name : aug.name

/** 챔피언 역할 표시 순서 (RN CHAMPION_TAGS) */
export const CHAMPION_TAGS = ['Fighter', 'Assassin', 'Mage', 'Tank', 'Marksman', 'Support'] as const

const TAG_LABELS_KO: Record<string, string> = {
  Fighter: '전사',
  Mage: '마법사',
  Assassin: '암살자',
  Tank: '탱커',
  Marksman: '원거리',
  Support: '서포터',
}

/** 역할 라벨 (RN CHAMPION_TAG_LABELS). en은 태그 그대로 */
export const championTagLabel = (tag: string, locale: Locale): string =>
  locale === 'ko' ? (TAG_LABELS_KO[tag] ?? tag) : tag

/** 드래프트에서 헤드라이너로 얻은 것. 빌드와 함께 저장한다(storage.md §2.1) */
export interface BuildHeadliner {
  id: string
  /** 펜타킬 — 강화한 순서대로 */
  skills: SkillKey[]
  /** HEARTSTEEL — 고른 스티커, 중복 가능 */
  stickers: string[]
}

/**
 * 저장본·라우트 파라미터의 헤드라이너를 해석한다. 객체가 아니거나 id가 문자열이 아니면 undefined.
 * 모르는 헤드라이너 ID·스티커는 남긴다 — 다음 쓰기에서 미래 데이터가 지워지지 않게.
 */
export function parseBuildHeadliner(raw: unknown): BuildHeadliner | undefined {
  if (!raw || typeof raw !== 'object') return undefined
  const { id, skills, stickers } = raw as Record<string, unknown>
  if (typeof id !== 'string') return undefined
  return {
    id,
    skills: Array.isArray(skills) ? skills.filter((s): s is SkillKey => SKILL_KEYS.includes(s)) : [],
    stickers: Array.isArray(stickers) ? stickers.filter((s): s is string => typeof s === 'string') : [],
  }
}
