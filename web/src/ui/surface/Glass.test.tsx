import { readFileSync } from 'node:fs'
import { renderToString } from 'react-dom/server'
import { expect, test } from 'vitest'
import { GlassButton, GlassSurface } from './Glass.tsx'

const css = readFileSync(new URL('./glass.module.css', import.meta.url), 'utf8')

test('GlassSurface: div, 호출측 속성·자식 유지', () => {
  const html = renderToString(
    <GlassSurface id="x" style={{ borderRadius: 'var(--radius-lg)' }}>
      <b>안</b>
    </GlassSurface>,
  )
  expect(html).toMatch(/^<div[^>]*id="x"/)
  expect(html).toContain('border-radius:var(--radius-lg)')
  expect(html).toContain('<b>안</b>')
})

test('backdrop-filter 미지원이면 불투명 채움, 지원하면 흐림', () => {
  const [plain, supports] = css.split('@supports')
  expect(plain).toMatch(/\.glass \{[^}]*background: var\(--ios-content-glass-fill\)/)
  expect(plain).not.toMatch(/backdrop-filter:/)
  expect(supports).toMatch(/backdrop-filter: blur\(var\(--gl-blur\)\)/)
  expect(css).toMatch(/border-width: var\(--glass-rim-width\)/)
})

test('GlassButton: 라벨 없으면 aria-label 원, type=button, 기호 22', () => {
  const html = renderToString(<GlassButton aria-label="닫기" icon={{ kind: 'sf', name: 'xmark' }} onClick={() => {}} />)
  expect(html).toMatch(/^<button type="button"[^>]*aria-label="닫기"/)
  expect(html).toContain('width:22px')
  const pill = renderToString(<GlassButton label="완료" tint />)
  expect(pill).toContain('완료</button>')
  expect(css).toMatch(/\.button:active:not\(:disabled\) \{\s*opacity: 0\.7/)
  expect(css).toMatch(/\.button:focus-visible/)
})
