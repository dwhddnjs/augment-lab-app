// 아이템 스탯 합산·요약 (spec data.md §6.1·§6.2, RN src/features/items/stats.ts 그대로)
// 비율 키(attackspeed·crit·lifesteal…)는 0.4 = 40%로 저장돼 있어 % 표시 항목은 ×100 해서 돌려준다.
import type { Locale } from '../data/locale.ts'
import type { ChampionStats, ItemStats } from '../data/models.ts'

export interface StatValue {
  /** 챔피언 기본값 */
  base: number
  /** 아이템으로 더해진 양 */
  added: number
  total: number
}

/** 표시 순서. 앞 13개(core)는 0이어도 보이고, 나머지는 값이 있을 때만 보인다 */
export const STAT_DISPLAY_ORDER = [
  'hp',
  'hpregen',
  'mp',
  'mpregen',
  'attackdamage',
  'abilitypower',
  'armor',
  'spellblock',
  'attackspeed',
  'abilityhaste',
  'crit',
  'movespeed',
  'attackrange',
  'critdamage',
  'lethality',
  'armorpen',
  'magicpenFlat',
  'magicpenPercent',
  'lifesteal',
  'omnivamp',
  'tenacity',
  'healshield',
  'adaptive',
] as const

export type StatKey = (typeof STAT_DISPLAY_ORDER)[number]
export type ComputedStats = Record<StatKey, StatValue>

export interface StatMeta {
  ko: string
  en: string
  unit?: '%'
  /** 값이 0이어도 항상 보인다 */
  core?: boolean
  /** 표시 소수 자릿수(기본 0) */
  decimals?: number
}

export const STAT_LABELS: Record<StatKey, StatMeta> = {
  hp: { ko: '체력', en: 'Health', core: true },
  hpregen: { ko: '체력 재생', en: 'Health Regen', core: true, decimals: 1 },
  mp: { ko: '마나', en: 'Mana', core: true },
  mpregen: { ko: '마나 재생', en: 'Mana Regen', core: true, decimals: 1 },
  attackdamage: { ko: '공격력', en: 'Attack Damage', core: true },
  abilitypower: { ko: '주문력', en: 'Ability Power', core: true },
  armor: { ko: '방어력', en: 'Armor', core: true },
  spellblock: { ko: '마법 저항력', en: 'Magic Resist', core: true },
  attackspeed: { ko: '공격 속도', en: 'Attack Speed', core: true, decimals: 3 },
  abilityhaste: { ko: '스킬 가속', en: 'Ability Haste', core: true },
  crit: { ko: '치명타 확률', en: 'Crit Chance', unit: '%', core: true, decimals: 1 },
  movespeed: { ko: '이동 속도', en: 'Move Speed', core: true },
  attackrange: { ko: '사거리', en: 'Attack Range', core: true },
  critdamage: { ko: '치명타 피해량', en: 'Crit Damage', unit: '%', decimals: 1 },
  lethality: { ko: '물리 관통력', en: 'Lethality' },
  armorpen: { ko: '방어구 관통력', en: 'Armor Pen', unit: '%', decimals: 1 },
  magicpenFlat: { ko: '마법 관통력', en: 'Magic Pen' },
  magicpenPercent: { ko: '마법 관통력(%)', en: 'Magic Pen (%)', unit: '%', decimals: 1 },
  lifesteal: { ko: '생명력 흡수', en: 'Life Steal', unit: '%', decimals: 1 },
  omnivamp: { ko: '모든 피해 흡혈', en: 'Omnivamp', unit: '%', decimals: 1 },
  tenacity: { ko: '강인함', en: 'Tenacity', unit: '%', decimals: 1 },
  healshield: { ko: '회복 및 보호막', en: 'Heal & Shield', unit: '%', decimals: 1 },
  adaptive: { ko: '적응형 능력치', en: 'Adaptive Force' },
}

const sv = (base: number, total: number): StatValue => ({ base, added: total - base, total })

// 합산 순서가 RN과 같아야 부동소수점 끝자리까지 같다
const ITEM_KEYS = [
  'hp', 'mp', 'attackdamage', 'abilitypower', 'armor', 'spellblock', 'abilityhaste', 'lethality',
  'magicpenFlat', 'movespeedFlat', 'adaptive', 'attackspeed', 'movespeedPercent', 'hpregen', 'mpregen',
  'crit', 'critdamage', 'armorpen', 'magicpenPercent', 'lifesteal', 'omnivamp', 'tenacity', 'healshield',
] as const satisfies readonly (keyof ItemStats)[]

/** 레벨 1 기본 스탯 + 아이템 스탯 → 표시 수치 */
export function computeStats(base: ChampionStats, itemStatsList: ItemStats[]): ComputedStats {
  const s = Object.fromEntries(ITEM_KEYS.map((k) => [k, 0])) as Record<(typeof ITEM_KEYS)[number], number>
  for (const it of itemStatsList) for (const k of ITEM_KEYS) s[k] += it[k] ?? 0

  return {
    hp: sv(base.hp, base.hp + s.hp),
    hpregen: sv(base.hpregen, base.hpregen * (1 + s.hpregen)),
    mp: sv(base.mp, base.mp + s.mp),
    mpregen: sv(base.mpregen, base.mpregen * (1 + s.mpregen)),
    attackdamage: sv(base.attackdamage, base.attackdamage + s.attackdamage),
    abilitypower: sv(0, s.abilitypower),
    armor: sv(base.armor, base.armor + s.armor),
    spellblock: sv(base.spellblock, base.spellblock + s.spellblock),
    attackspeed: sv(base.attackspeed, base.attackspeed * (1 + s.attackspeed)),
    abilityhaste: sv(0, s.abilityhaste),
    crit: sv(0, Math.min(100, base.crit + s.crit * 100)),
    critdamage: sv(0, s.critdamage * 100),
    lethality: sv(0, s.lethality),
    armorpen: sv(0, s.armorpen * 100),
    magicpenFlat: sv(0, s.magicpenFlat),
    magicpenPercent: sv(0, s.magicpenPercent * 100),
    lifesteal: sv(0, s.lifesteal * 100),
    omnivamp: sv(0, s.omnivamp * 100),
    movespeed: sv(base.movespeed, (base.movespeed + s.movespeedFlat) * (1 + s.movespeedPercent)),
    tenacity: sv(0, s.tenacity * 100),
    healshield: sv(0, s.healshield * 100),
    attackrange: sv(base.attackrange, base.attackrange),
    adaptive: sv(0, s.adaptive),
  }
}

/** ItemStats에서 %로 표기하는 비율 키(0.4 = 40%) */
const RATIO_KEYS = new Set<string>([
  'attackspeed', 'movespeedPercent', 'hpregen', 'mpregen', 'crit', 'critdamage',
  'armorpen', 'magicpenPercent', 'lifesteal', 'omnivamp', 'tenacity', 'healshield',
])

/** ItemStats 전용 키 → STAT_LABELS 키. 나머지는 이름이 같다 */
const LABEL_ALIAS: Record<string, StatKey> = { movespeedFlat: 'movespeed', movespeedPercent: 'movespeed' }

/** 아이템 한 개 스탯을 "공격력 40 · 공격 속도 25%" 한 줄로. 순서는 JSON 키 순서, 모르는 키는 뺀다 */
export function formatItemStats(stats: ItemStats, locale: Locale): string {
  return Object.entries(stats)
    .flatMap(([key, value]: [string, number]) => {
      const meta = value ? STAT_LABELS[(LABEL_ALIAS[key] ?? key) as StatKey] : undefined
      if (!meta) return []
      const ratio = RATIO_KEYS.has(key)
      return `${meta[locale]} ${parseFloat((ratio ? value * 100 : value).toFixed(1))}${ratio ? '%' : ''}`
    })
    .join(' · ')
}
