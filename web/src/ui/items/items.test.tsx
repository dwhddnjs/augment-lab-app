import { renderToString } from 'react-dom/server'
import { expect, test, vi } from 'vitest'
import { loadGameData } from '../../core/data/load.ts'
import { ItemFilterBar } from './ItemFilterBar.tsx'
import { ItemIcon } from './ItemIcon.tsx'
import { addedText, formatNumber, ItemStatPanel } from './ItemStatPanel.tsx'

vi.mock('../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
const data = await loadGameData('ko')
const item = data.itemsById.get('3031')!

test('아이콘: 칸-4 이미지, 선택이면 ✓·aria-pressed, onClick 없으면 표시만', () => {
  const on = renderToString(<ItemIcon item={item} size={48} selected onClick={() => {}} />)
  expect(on).toContain('aria-pressed="true"')
  expect(on).toContain('width:48px;height:48px')
  expect(on).toContain('width="44"')
  expect(on).toContain('✓')
  const off = renderToString(<ItemIcon item={item} />)
  expect(off).not.toContain('<button')
  expect(off).not.toContain('✓')
  expect(off).toContain('width:100%;height:auto')
})

test('필터: 8탭, null이면 전체 활성, 역할은 CDragon mask', () => {
  const html = renderToString(<ItemFilterBar active={null} onChange={() => {}} />)
  expect(html.match(/<button/g)).toHaveLength(8)
  expect(html).toMatch(/aria-pressed="true" aria-label="전체"/)
  expect(html).toContain('npe-ft-role-icon-fighter.png')
  const tank = renderToString(<ItemFilterBar active="tank" onChange={() => {}} />)
  expect(tank).toMatch(/aria-pressed="true" aria-label="탱커"/)
  expect(tank).toMatch(/aria-pressed="false" aria-label="전체"/)
})

test('스탯: 증가분 accent, 공격 속도는 % 증가율, 마나 없는 챔피언은 마나 숨김', () => {
  expect(formatNumber(0.6251, 3)).toBe('0.625')
  expect(formatNumber(2.5, 0)).toBe('3')
  expect(addedText('attackspeed', { base: 0.625, added: 0.25, total: 0.875 })).toBe('+40%')
  expect(addedText('crit', { base: 0, added: 25, total: 25 })).toBe('+25%')
  expect(addedText('hp', { base: 600, added: 0, total: 600 })).toBeNull()

  const garen = data.championsById.get('Garen')!
  const html = renderToString(<ItemStatPanel baseStats={garen.stats} itemStats={[item.stats]} />)
  expect(html).not.toContain('<dt>마나</dt>')
  expect(html).toContain('<dt>체력</dt>')
  expect(html).toMatch(/<dt>공격력<\/dt><dd>\d+<span class="[^"]+"> \(\+\d+\)<\/span><\/dd>/)
  expect(html).toContain('border-color:var(--border-subtle)')
})
