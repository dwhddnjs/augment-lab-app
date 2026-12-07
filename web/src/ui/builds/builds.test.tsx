import { renderToString } from 'react-dom/server'
import { afterEach, beforeAll, expect, test, vi } from 'vitest'
import { gameData, loadGameData } from '../../core/data/load.ts'
import type { SavedBuild } from '../../core/storage/builds.ts'
import { augmentFit, BuildCard, LONG_PRESS_MS, longPressHandlers, stageColor } from './BuildCard.tsx'
import { dayLabel, isWithinWeek } from './date.ts'

vi.mock('../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
beforeAll(() => loadGameData('ko'))
afterEach(() => vi.useRealTimers())

const build = (over: Partial<SavedBuild> = {}): SavedBuild => ({
  id: 'b1',
  mode: 'aram',
  championId: 'Jinx',
  augmentIds: [],
  itemIds: [],
  createdAt: '2026-12-07T03:00:00.000Z',
  ...over,
})

test('날짜: 오늘·어제·M.D·다른 해 Y.M.D·못 읽으면 빈 문자열 (로컬 자정 기준)', () => {
  const now = new Date(2026, 11, 7, 0, 5)
  expect(dayLabel(new Date(2026, 11, 7, 0, 1).toISOString(), 'ko', now)).toBe('오늘')
  expect(dayLabel(new Date(2026, 11, 6, 23, 59).toISOString(), 'ko', now)).toBe('어제')
  expect(dayLabel(new Date(2026, 11, 6, 23, 59).toISOString(), 'en', now)).toBe('Yesterday')
  expect(dayLabel(new Date(2026, 10, 18, 12).toISOString(), 'en', now)).toBe('11.18')
  expect(dayLabel(new Date(2025, 2, 2, 12).toISOString(), 'ko', now)).toBe('2025.3.2')
  expect(dayLabel('2026-12-07T03:00:00Z', 'ko', new Date('2026-12-07T04:00:00Z'))).not.toBe('') // 밀리초 없는 ISO
  expect(dayLabel('garbage', 'ko', now)).toBe('')
  expect(isWithinWeek(new Date(2026, 11, 1, 12).toISOString(), now)).toBe(true)
  expect(isWithinWeek(new Date(2026, 10, 30, 12).toISOString(), now)).toBe(false)
})

test('증강 칸 수·조명색', () => {
  expect(augmentFit(160)).toBe(4) // (160 − 24 + 4) / 30
  expect(augmentFit(200)).toBe(6)
  expect(stageColor(build({ custom: true }))).toBe('var(--accent)')
  expect(stageColor(build({ headliner: { id: 'kda', skills: [], stickers: [] } }))).toBe('var(--headliner-kda)')
  expect(stageColor(build({ headliner: { id: 'future', skills: [], stickers: [] } }))).toBeNull()
  expect(stageColor(build())).toBeNull()
})

test('카드: 다크 고정·크기·배지·넘치는 증강 +n·모르는 챔피언', () => {
  const ids = gameData('ko').augments.slice(0, 8).map((a) => a.id)
  const kda = renderToString(
    <BuildCard build={build({ augmentIds: ids, headliner: { id: 'kda', skills: [], stickers: [] } })} width={160} onOpen={() => {}} onDelete={() => {}} />,
  )
  expect(kda).toContain('data-theme="dark"')
  expect(kda).toContain('width:160px;height:228.57')
  expect(kda).toContain('--tone:var(--headliner-kda)')
  expect(kda).toContain('url(/img/headliners_kda_mark.png)')
  expect(kda).toContain('+5') // 4칸 중 3개 + "+5"
  expect(kda).toContain('aria-label="빌드 삭제"')
  expect(kda).toContain('champion/centered/Jinx_0.jpg')

  const custom = renderToString(<BuildCard build={build({ custom: true })} width={160} onOpen={() => {}} onDelete={() => {}} />)
  expect(custom).toContain('aria-label="커스텀 빌드"')
  expect(custom).toContain('--tone:var(--accent)')

  const plain = renderToString(<BuildCard build={build({ championId: 'Nope' })} width={160} onOpen={() => {}} onDelete={() => {}} />)
  expect(plain).toContain('알 수 없는 챔피언')
  expect(plain).not.toContain('--tone')
  expect(plain).not.toContain('<img')
})

test('길게 누르기: 터치 500ms → 삭제, 뒤따르는 클릭은 삼킴 · 마우스·움직임은 무시 · contextmenu는 바로', () => {
  vi.useFakeTimers()
  const st = { fired: false, x: 0, y: 0 }
  const onLong = vi.fn()
  const h = longPressHandlers(st, onLong)
  const touch = { pointerType: 'touch' as const, clientX: 10, clientY: 10 }
  const click = (detail = 1) => ({ detail, preventDefault: vi.fn(), stopPropagation: vi.fn() })

  h.onPointerDown(touch)
  vi.advanceTimersByTime(LONG_PRESS_MS - 1)
  expect(onLong).not.toHaveBeenCalled()
  vi.advanceTimersByTime(1)
  expect(onLong).toHaveBeenCalledTimes(1)
  h.onContextMenu({ preventDefault: vi.fn() }) // Android는 길게 누르면 contextmenu도 온다 → 두 번 열지 않는다
  expect(onLong).toHaveBeenCalledTimes(1)
  const swallowed = click()
  h.onClickCapture(swallowed)
  expect(swallowed.stopPropagation).toHaveBeenCalled()

  h.onPointerDown(touch) // 스크롤로 움직이면 취소
  h.onPointerMove({ pointerType: 'touch' as const, clientX: 10, clientY: 30 })
  vi.advanceTimersByTime(LONG_PRESS_MS)
  h.onPointerDown({ ...touch, pointerType: 'mouse' as const }) // 마우스는 누르고 있어도 열지 않는다
  vi.advanceTimersByTime(LONG_PRESS_MS)
  expect(onLong).toHaveBeenCalledTimes(1)
  const normal = click()
  h.onClickCapture(normal)
  expect(normal.stopPropagation).not.toHaveBeenCalled()

  const menu = { preventDefault: vi.fn() } // 우클릭·메뉴 키
  h.onContextMenu(menu)
  expect(menu.preventDefault).toHaveBeenCalled()
  expect(onLong).toHaveBeenCalledTimes(2)
  const keyboard = click(0) // 그 뒤 키보드 Enter는 그대로 연다
  h.onClickCapture(keyboard)
  expect(keyboard.stopPropagation).not.toHaveBeenCalled()
})
