// 골든 값은 iOS ItemMathTests(RN stats.ts·item-filters.ts를 tsx로 실행해 뽑은 값)와 같다. 입력을 고정해 패치에 흔들리지 않는다.
import { describe, expect, it } from 'vitest'
import { loadGameData } from '../data/load.ts'
import type { ChampionStats, Item, ItemStats } from '../data/models.ts'
import { ITEM_CATEGORIES, ITEM_FILTERS } from './filters.ts'
import { computeStats, formatItemStats, STAT_DISPLAY_ORDER } from './stats.ts'
import { cleanItemDescription } from './text.ts'

const base: ChampionStats = {
  hp: 650, hpperlevel: 114, mp: 0, mpperlevel: 0, movespeed: 345, armor: 38, armorperlevel: 4.8,
  spellblock: 32, spellblockperlevel: 2.05, attackrange: 175, hpregen: 3, hpregenperlevel: 0.5,
  mpregen: 0, mpregenperlevel: 0, crit: 0, critperlevel: 0, attackdamage: 60, attackdamageperlevel: 0,
  attackspeedperlevel: 2.5, attackspeed: 0.651,
}

// [StatKey, base, added, total] — STAT_DISPLAY_ORDER 순서. 안 적힌 키는 (0,0,0)이 아니라 아래 공통값
const unchanged: Record<string, [number, number, number]> = {
  hp: [650, 0, 650], hpregen: [3, 0, 3], attackdamage: [60, 0, 60], armor: [38, 0, 38], spellblock: [32, 0, 32],
  attackspeed: [0.651, 0, 0.651], movespeed: [345, 0, 345], attackrange: [175, 0, 175],
}
const cases: [ItemStats[], Record<string, [number, number, number]>][] = [
  [
    [{ attackdamage: 40, attackspeed: 0.25, lifesteal: 0.1 }, { crit: 0.25, critdamage: 0.4, movespeedPercent: 0.07 }],
    {
      attackdamage: [60, 40, 100], attackspeed: [0.651, 0.16274999999999995, 0.81375], crit: [0, 25, 25],
      movespeed: [345, 24.150000000000034, 369.15000000000003], critdamage: [0, 40, 40], lifesteal: [0, 10, 10],
    },
  ],
  [
    [{ hp: 300, abilityhaste: 20, movespeedFlat: 25, hpregen: 1 }, { crit: 0.5 }, { crit: 0.5 }, { crit: 0.5 }],
    { hp: [650, 300, 950], hpregen: [3, 3, 6], abilityhaste: [0, 20, 20], crit: [0, 100, 100], movespeed: [345, 25, 370] },
  ],
  [[], {}],
]

describe('computeStats', () => {
  it('표시 순서: 핵심 13개 + 추가 10개', () => {
    expect(STAT_DISPLAY_ORDER).toHaveLength(23)
    expect(STAT_DISPLAY_ORDER.slice(0, 13).at(-1)).toBe('attackrange')
  })
  it.each(cases.map((c, i) => [i, ...c] as const))('골든 %i', (_, items, changed) => {
    const got = computeStats(base, items)
    expect(Object.keys(got).sort()).toEqual([...STAT_DISPLAY_ORDER].sort())
    for (const k of STAT_DISPLAY_ORDER) {
      const [b, a, t] = changed[k] ?? unchanged[k] ?? [0, 0, 0]
      expect(got[k], k).toEqual({ base: b, added: a, total: t })
    }
  })
})

describe('formatItemStats', () => {
  it.each<[ItemStats, string, string]>([
    [{ attackdamage: 40, attackspeed: 0.25, lifesteal: 0.1 }, '공격력 40 · 공격 속도 25% · 생명력 흡수 10%', 'Attack Damage 40 · Attack Speed 25% · Life Steal 10%'],
    [{ movespeedFlat: 25 }, '이동 속도 25', 'Move Speed 25'],
    [{ movespeedPercent: 0.07, hp: 250 }, '이동 속도 7% · 체력 250', 'Move Speed 7% · Health 250'],
    [{ hpregen: 1, mpregen: 0.5 }, '체력 재생 100% · 마나 재생 50%', 'Health Regen 100% · Mana Regen 50%'],
    [{ abilityhaste: 0, armor: 30 }, '방어력 30', 'Armor 30'],
    [{ crit: 0.155 }, '치명타 확률 15.5%', 'Crit Chance 15.5%'],
    [{ unknownStat: 5, magicpenFlat: 18 } as ItemStats, '마법 관통력 18', 'Magic Pen 18'],
    [{ omnivamp: 0.035 }, '모든 피해 흡혈 3.5%', 'Omnivamp 3.5%'],
    [{ lethality: 1.45 }, '물리 관통력 1.4', 'Lethality 1.4'], // toFixed: 1.45 = 1.4499…
    [{ crit: 0.0145 }, '치명타 확률 1.5%', 'Crit Chance 1.5%'],
  ])('%j', (stats, ko, en) => {
    expect(formatItemStats(stats, 'ko')).toBe(ko)
    expect(formatItemStats(stats, 'en')).toBe(en)
  })
  it('데이터의 JSON 키 순서를 따른다', async () => {
    const d = await loadGameData('ko')
    expect(formatItemStats(d.itemsById.get('3153')!.stats, 'ko')).toBe('공격력 40 · 공격 속도 25% · 생명력 흡수 10%')
  })
})

describe('ITEM_FILTERS', () => {
  const items: [string, string[]][] = [
    ['2065', ['Health', 'Aura']],
    ['9001', ['Damage', 'Health']],
    ['9002', ['Damage', 'Health', 'CriticalStrike']],
    ['9003', ['CriticalStrike']],
    ['9004', ['ArmorPenetration']],
    ['9005', ['ArmorPenetration', 'Health']],
    ['9006', ['SpellDamage']],
    ['9007', ['MagicPenetration']],
    ['9008', ['Armor']],
    ['9009', ['HealthRegen', 'Damage']],
    ['9010', ['Aura']],
    ['9011', ['ManaRegen']],
    ['9012', ['ManaRegen', 'Damage']],
    ['9013', ['Boots', 'Armor']],
    ['3814', ['Damage', 'CriticalStrike']],
    ['9014', ['GoldPer', 'Damage']],
    ['9015', []],
  ]
  const expected: Record<string, string[]> = {
    all: items.map(([id]) => id),
    fighter: ['9001'],
    marksman: ['9002', '9003'],
    assassin: ['9004', '3814'],
    mage: ['9006', '9007'],
    tank: ['9008'],
    support: ['2065', '9010', '9011', '9014'],
    boots: ['9013'],
  }

  it('8종, 오버라이드 32개, 골든', () => {
    expect(ITEM_FILTERS.map((f) => f.key)).toEqual(['all', 'fighter', 'marksman', 'assassin', 'mage', 'tank', 'support', 'boots'])
    expect(Object.keys(ITEM_CATEGORIES)).toHaveLength(32)
    const list = items.map(([id, tags]) => ({ id, tags }) as Item)
    for (const f of ITEM_FILTERS) expect(list.filter(f.predicate).map((i) => i.id), f.key).toEqual(expected[f.key])
  })
})

describe('cleanItemDescription', () => {
  it('<stats> 블록을 걷고 고유 효과만', () => {
    expect(
      cleanItemDescription('<mainText><stats>공격력 <attention>75</attention><br>방어력 30</stats><br><br><passive>고유</passive> 효과</mainText>'),
    ).toBe('고유 효과')
  })
})
