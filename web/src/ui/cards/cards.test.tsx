import { renderToString } from 'react-dom/server'
import { expect, test } from 'vitest'
import type { Augment } from '../../core/data/models.ts'
import { AugmentTile } from './AugmentTile.tsx'
import { cardHeight, cardText, cardWidthFor, descLineCount, RarityCardFrame, splitAmounts } from './RarityCardFrame.tsx'

const aug: Augment = {
  id: 'x',
  name: '테스트 증강',
  description: '처치 시 250골드와<br>1,000 gold, 3원을 얻습니다.',
  rarity: 'gold',
  iconPath: '',
  modes: ['aram'],
}

test('골드 수치만 홀수 조각으로 나뉜다', () => {
  expect(splitAmounts('처치 시 250골드와 1,000 gold, 3원 그리고 5초')).toEqual(['처치 시 ', '250골드', '와 ', '1,000 gold', ', ', '3원', ' 그리고 5초'])
  expect(splitAmounts('수치 없음')).toEqual(['수치 없음'])
})

test('비율 14:9, 폭 계산, 설명 줄 수', () => {
  expect(cardHeight(110)).toBe(171)
  expect(cardWidthFor(390, 844)).toBe(98) // (390-48-48)/3 = 98, 높이 상한 303
  expect(cardWidthFor(1440, 400)).toBe(144) // 400·0.56/(14/9) = 144
  expect(descLineCount(110, false, 1)).toBe(4)
  expect(descLineCount(110, false, 2)).toBe(3)
  expect(descLineCount(90, true, 1)).toBeGreaterThanOrEqual(1)
})

test('카드: 다크 고정, 아트 두 겹, 골드 수치 강조, 일반은 그림자·compact는 없음', () => {
  const html = renderToString(<RarityCardFrame augment={aug} cardWidth={110} />)
  expect(html).toContain('data-theme="dark"')
  expect(html).toContain('url(/img/augment_card_frame_gold.png), url(/img/augment_card_bg.png)')
  expect(html).toContain('width:110px;height:171px')
  expect(html).toContain('--c-blur-in:1.3px;--c-blur-out:6.2px')
  expect(html).toMatch(/<span class="[^"]*">250골드<\/span>/)
  expect(html).toContain('var(--rarity-gold)') // 아이콘 없을 때 희귀도 글리프
  expect(renderToString(<RarityCardFrame augment={aug} cardWidth={90} compact />)).not.toContain('--c-blur-in')
})

test('타일: 테두리 희귀도색, 아이콘 0.75, 글리프 그 0.8', () => {
  const html = renderToString(<AugmentTile iconPath="" rarity="prismatic" size={44} />)
  expect(html).toContain('data-theme="dark"')
  expect(html).toContain('border-color:var(--rarity-prismatic)')
  expect(html).toContain('background:var(--hero-tile-bg)')
  expect(html).toContain('width:33px') // 이미지 상자 round(44·0.75)
  expect(html).toContain('font-size:26px') // round(33·0.8)
})

test('cardText: 글자는 카드 폭에 비례하고 작은 카드에선 바닥값', () => {
  expect(cardText(110, false)).toMatchObject({ name: 12, desc: 9 })
  expect(cardText(272, false)).toMatchObject({ name: 16.5, desc: 12 })
  expect(cardText(90, true)).toMatchObject({ name: 10, desc: 7.5 })
})
