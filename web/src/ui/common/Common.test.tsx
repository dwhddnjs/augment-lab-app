import { readFileSync } from 'node:fs'
import { renderToString } from 'react-dom/server'
import { expect, test } from 'vitest'
import { EmptyState, MoreLink, Pill, SearchField, Segmented, SettingsRow, SettingsSection, TierMark } from './Common.tsx'
import { ConfirmDialog, Drawer, Sheet } from './Modal.tsx'
import { DRAWER_SPRING, springEasing } from './spring.ts'

const css = readFileSync(new URL('./common.module.css', import.meta.url), 'utf8')

test('MoreLink: 버튼 + chevron SVG(6.3×11.6)', () => {
  const html = renderToString(<MoreLink label="전체 보기" onClick={() => {}} />)
  expect(html).toMatch(/^<button type="button"[^>]*>전체 보기<span/)
  expect(html).toContain('viewBox="0 0 6.3 11.6"')
})

test('SettingsRow: onClick=버튼+chevron, href=새 탭 링크, 둘 다 없으면 정적 행', () => {
  const icon = { kind: 'sf', name: 'globe' } as const
  expect(renderToString(<SettingsRow label="언어" icon={icon} iconColor="var(--accent)" value="한국어" onClick={() => {}} />)).toMatch(
    /^<button type="button".*한국어<\/span><svg/,
  )
  const link = renderToString(<SettingsRow label="GitHub" icon={icon} iconColor="var(--accent)" href="https://example.com" />)
  expect(link).toMatch(/^<a [^>]*href="https:\/\/example.com" target="_blank" rel="noopener noreferrer"/)
  const plain = renderToString(<SettingsRow label="버전" icon={<svg />} iconColor="var(--accent)" value="web" />)
  expect(plain).toMatch(/^<div/)
  expect(plain).not.toContain('viewBox')
})

test('SettingsSection: 꼬리글 없으면 아래 여백, 한글 꼬리글은 줄 간격 다르게', () => {
  expect(renderToString(<SettingsSection header="정보">x</SettingsSection>)).toMatch(/<h2[^>]*>정보<\/h2>.*<div class="[^"]*"><\/div><\/section>$/)
  const ko = renderToString(<SettingsSection footer="비공식 앱입니다.">x</SettingsSection>)
  const en = renderToString(<SettingsSection footer="Unofficial app.">x</SettingsSection>)
  expect(ko.match(/<p class="([^"]*)"/)?.[1]?.split(' ').length).toBe(2)
  expect(en.match(/<p class="([^"]*)"/)?.[1]?.split(' ').length).toBe(1)
})

test('TierMark: 등급색 변수, 크기별 자간', () => {
  const html = renderToString(<TierMark tier="S" size="heading" style={{ borderRadius: 'var(--radius-full)' }} />)
  expect(html).toContain('--tm:var(--tier-s)')
  expect(html).toContain('border-radius:var(--radius-full)')
  expect(css).toMatch(/\.tierHeading \{[^}]*letter-spacing: 2px/)
  expect(css).toMatch(/\.tierLabel \{[^}]*letter-spacing: 1px/)
})

test('Segmented: 라디오 묶음, 선택 위치를 --i로', () => {
  const opts = [
    { value: 'all', label: '전체' },
    { value: 'aram', label: '칼바람' },
    { value: 'custom', label: '커스텀' },
  ] as const
  const html = renderToString(<Segmented aria-label="필터" options={opts} value="aram" onChange={() => {}} />)
  expect(html).toMatch(/^<div role="radiogroup" aria-label="필터"/)
  expect(html).toContain('--n:3;--i:1')
  expect(html.match(/type="radio"/g)).toHaveLength(3)
  expect(html).toMatch(/checked="" value="aram"/)
})

test('SearchField: 값이 있을 때만 지우기', () => {
  const empty = renderToString(<SearchField value="" onChange={() => {}} clearLabel="지우기" placeholder="챔피언 검색" />)
  expect(empty).toContain('type="search"')
  expect(empty).toContain('placeholder="챔피언 검색"')
  expect(empty).not.toContain('aria-label="지우기"')
  expect(renderToString(<SearchField value="아" onChange={() => {}} clearLabel="지우기" />)).toContain('aria-label="지우기"')
})

test('Pill·EmptyState', () => {
  expect(renderToString(<Pill tone="accent">변경</Pill>)).toMatch(/^<button type="button" class="[^"]+">변경<\/button>$/)
  expect(css).toMatch(/\.pill:active:not\(:disabled\) \{\s*opacity: 0\.55/)
  expect(renderToString(<EmptyState>없어요</EmptyState>)).toMatch(/^<p class="[^"]+">없어요<\/p>$/)
})

test('springEasing: 0에서 1로 끝나고, 과감쇠 서랍은 넘치지 않는다', () => {
  const stops = [...DRAWER_SPRING.easing.matchAll(/(-?[\d.]+) [\d.]+%/g)].map((m) => Number(m[1]))
  expect(stops[0]).toBe(0)
  expect(stops.at(-1)).toBe(1)
  expect(stops.every((y, i) => i === 0 || y >= stops[i - 1]!)).toBe(true)
  expect(DRAWER_SPRING.ms).toBeGreaterThan(2000)
  // 부족 감쇠는 살짝 넘친다
  const bouncy = springEasing({ stiffness: 400, damping: 10 })
  expect(Math.max(...[...bouncy.easing.matchAll(/([\d.]+) [\d.]+%/g)].map((m) => Number(m[1])))).toBeGreaterThan(1)
})

test('Drawer·Sheet·ConfirmDialog: 서버 렌더엔 아무것도 없다(클라이언트에서 body로 옮겨 연다)', () => {
  expect(renderToString(<Drawer open onClose={() => {}} aria-label="픽 현황">x</Drawer>)).toBe('')
  expect(renderToString(<Sheet open onClose={() => {}}>x</Sheet>)).toBe('')
  expect(renderToString(<ConfirmDialog open title="나갈까요?" confirmLabel="나가기" onConfirm={() => {}} />)).toBe('')
  const modal = readFileSync(new URL('./modal.module.css', import.meta.url), 'utf8')
  expect(modal).toMatch(/\.drawerPanel \{[^}]*width: min\(340px, 38vw\)/)
  expect(modal).toMatch(/\.alertPanel \{[^}]*width: min\(320px/)
  expect(modal).toMatch(/:global\(html\):has\(\.dialog\[open\]\) \{\s*overflow: hidden/)
})
