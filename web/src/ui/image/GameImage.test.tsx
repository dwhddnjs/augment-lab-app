import { renderToString } from 'react-dom/server'
import { expect, test } from 'vitest'
import { AugmentImage, GameImage } from './GameImage.tsx'

test('첫 주소·lazy·async·크기·placeholder·페이드 시작값', () => {
  const html = renderToString(<GameImage src={['https://a/1.png', 'https://a/2.png']} width={48} height={32} alt="아리" />)
  expect(html).toContain('src="https://a/1.png"')
  expect(html).not.toContain('2.png')
  expect(html).toMatch(/loading="lazy"/)
  expect(html).toMatch(/decoding="async"/)
  expect(html).toMatch(/width="48"/)
  expect(html).toMatch(/height="32"/)
  expect(html).toContain('aspect-ratio:48 / 32')
  expect(html).toContain('background:var(--surface-raised)')
  expect(html).toContain('opacity:0')
  expect(html).toContain('transition:opacity 200ms')
})

test('priority면 eager + fetchpriority high', () => {
  const html = renderToString(<GameImage src="https://a/1.png" width={10} height={10} priority />)
  expect(html).toMatch(/loading="eager"/)
  expect(html).toMatch(/fetchPriority="high"/i)
})

test('빈 체인이면 fallback, 상자 크기는 유지', () => {
  const html = renderToString(<GameImage src={[]} width={20} height={20} fallback={<b>X</b>} />)
  expect(html).not.toContain('<img')
  expect(html).toContain('<b>X</b>')
  expect(html).toContain('width:20px')
})

test('AugmentImage: 로컬 아이콘 우선, bare(배경·페이드 없음), contain', () => {
  const local = renderToString(<AugmentImage iconPath="/lol-game-data/assets/x/Bees_small.png" size={40} />)
  expect(local).toContain('src="/img/augments_bees.png"')
  expect(local).not.toContain('surface-raised')
  expect(local).toContain('opacity:1')
  expect(local).toContain('object-fit:contain')
  const remote = renderToString(<AugmentImage iconPath="/lol-game-data/assets/x/Foo_small.png" size={40} />)
  expect(remote).toContain('foo_large.png')
  expect(renderToString(<AugmentImage iconPath="" size={40} fallback="G" />)).toContain('G')
})
