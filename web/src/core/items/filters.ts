// 아이템 선택 화면 카테고리 필터 (spec data.md §6.3, RN src/features/items/item-filters.ts 그대로)
import type { Item } from '../data/models.ts'

/** 태그 추론보다 우선하는 아이템별 분류 */
export const ITEM_CATEGORIES: Record<string, string[]> = {
  '2065': ['support'], // 슈렐리아의 군가
  '2517': ['fighter'], // 끝없는 갈망
  '2524': ['support'], // 밴들파이프
  '3050': ['support'], // 지크의 융합(명령)
  '3068': ['tank'], // 태양불꽃 방패
  '3072': ['marksman'], // 피바라기
  '3087': ['marksman'], // 스태틱의 단검
  '3091': ['fighter'], // 마법사의 최후
  '3107': ['support'], // 구원
  '3109': ['support'], // 기사의 맹세
  '3110': ['tank'], // 얼어붙은 심장
  '3139': ['marksman'], // 헤르메스의 시미터
  '3146': ['mage'], // 마법공학 총검
  '3156': ['fighter'], // 맬모셔스의 아귀
  '3190': ['support'], // 강철의 솔라리 펜던트
  '3222': ['support'], // 미카엘의 축복
  '3302': ['marksman'], // 경계
  '3504': ['support'], // 불타는 향로
  '3814': ['assassin'], // 밤의 끝자락
  '4005': ['support'], // 제국의 명령
  '4633': ['mage'], // 균열 생성기
  '4646': ['mage'], // 폭풍 쇄도
  '6616': ['support'], // 흐르는 물의 지팡이
  '6617': ['support'], // 월석 재생기
  '6620': ['support'], // 헬리아의 메아리
  '6621': ['support'], // 새벽심장
  '6664': ['tank'], // 공허한 광휘
  '6672': ['marksman'], // 크라켄 학살자
  '6692': ['fighter'], // 월식
  '6697': ['assassin'], // 오만
  '3119': ['tank'], // 혹한의 손길
  '3124': ['marksman'], // 구인수의 격노검
}

/** 신발은 boots·all 탭에만. 오버라이드가 있으면 그것만, 없으면 태그 추론 */
function itemInCategory(item: Item, key: string, tagFallback: () => boolean): boolean {
  if (key !== 'boots' && key !== 'all' && item.tags.includes('Boots')) return false
  const cats = ITEM_CATEGORIES[item.id]
  if (cats !== undefined) return cats.includes(key)
  if (key === 'boots') return item.tags.includes('Boots')
  return tagFallback()
}

export type ItemFilterKey = 'all' | 'fighter' | 'marksman' | 'assassin' | 'mage' | 'tank' | 'support' | 'boots'

export type ItemFilter = {
  key: ItemFilterKey
  ko: string
  en: string
  predicate: (item: Item) => boolean
} & ({ iconType: 'mci'; icon: string } | { iconType: 'cdragon'; classTag: string })

/** 탭 목록(표시 순서). cdragon 아이콘은 core/data/cdn.ts championClassIconUrl(classTag) */
export const ITEM_FILTERS: ItemFilter[] = [
  { key: 'all', ko: '전체', en: 'All', predicate: () => true, iconType: 'mci', icon: 'apps' },
  {
    key: 'fighter',
    ko: '전사',
    en: 'Fighter',
    predicate: (i) =>
      itemInCategory(
        i,
        'fighter',
        () =>
          i.tags.includes('Damage') &&
          (i.tags.includes('Health') || i.tags.includes('LifeSteal') || i.tags.includes('Mana') || i.tags.includes('Armor')) &&
          !i.tags.includes('CriticalStrike') &&
          !i.tags.includes('SpellDamage') &&
          !i.tags.includes('Aura') &&
          !i.tags.includes('Boots'),
      ),
    iconType: 'cdragon',
    classTag: 'Fighter',
  },
  {
    key: 'marksman',
    ko: '원거리딜러',
    en: 'Marksman',
    predicate: (i) => itemInCategory(i, 'marksman', () => i.tags.includes('CriticalStrike') && !i.tags.includes('Boots')),
    iconType: 'cdragon',
    classTag: 'Marksman',
  },
  {
    key: 'assassin',
    ko: '암살자',
    en: 'Assassin',
    predicate: (i) =>
      itemInCategory(
        i,
        'assassin',
        () =>
          i.tags.includes('ArmorPenetration') &&
          !i.tags.includes('CriticalStrike') &&
          !i.tags.includes('Health') &&
          !i.tags.includes('SpellDamage') &&
          !i.tags.includes('Boots'),
      ),
    iconType: 'cdragon',
    classTag: 'Assassin',
  },
  {
    key: 'mage',
    ko: '마법사',
    en: 'Mage',
    predicate: (i) =>
      itemInCategory(
        i,
        'mage',
        () => (i.tags.includes('SpellDamage') || i.tags.includes('MagicPenetration')) && !i.tags.includes('Boots'),
      ),
    iconType: 'cdragon',
    classTag: 'Mage',
  },
  {
    key: 'tank',
    ko: '탱커',
    en: 'Tank',
    predicate: (i) =>
      itemInCategory(
        i,
        'tank',
        () =>
          !i.tags.includes('Damage') &&
          !i.tags.includes('CriticalStrike') &&
          !i.tags.includes('SpellDamage') &&
          !i.tags.includes('ArmorPenetration') &&
          !i.tags.includes('Boots') &&
          (i.tags.includes('Armor') ||
            i.tags.includes('SpellBlock') ||
            i.tags.includes('Tenacity') ||
            i.tags.includes('HealthRegen')),
      ),
    iconType: 'cdragon',
    classTag: 'Tank',
  },
  {
    key: 'support',
    ko: '서포터',
    en: 'Support',
    predicate: (i) =>
      itemInCategory(
        i,
        'support',
        () =>
          !i.tags.includes('Boots') &&
          (i.tags.includes('Aura') ||
            i.tags.includes('SpellVamp') ||
            i.tags.includes('GoldPer') ||
            (i.tags.includes('ManaRegen') && !i.tags.includes('Damage') && !i.tags.includes('SpellDamage'))),
      ),
    iconType: 'cdragon',
    classTag: 'Support',
  },
  {
    key: 'boots',
    ko: '신발',
    en: 'Boots',
    predicate: (i) => itemInCategory(i, 'boots', () => i.tags.includes('Boots')),
    iconType: 'mci',
    icon: 'shoe-sneaker',
  },
]
