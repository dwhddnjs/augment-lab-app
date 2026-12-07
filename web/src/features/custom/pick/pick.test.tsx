import { afterEach, expect, test, vi } from 'vitest'
import { pickCardWidth } from './AugmentPickGrid.tsx'
import { LONG_PRESS_MS, PressGesture } from './PickDrag.tsx'

vi.mock('../../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
afterEach(() => vi.useRealTimers())

function setup() {
  vi.useFakeTimers()
  const log: string[] = []
  const g = new PressGesture({
    begin: (p) => log.push(`begin ${p.x},${p.y}`),
    move: (p) => log.push(`move ${p.x},${p.y}`),
    end: (p) => log.push(p ? `end ${p.x},${p.y}` : 'cancel'),
  })
  return { g, log }
}

test('짧은 클릭은 드래그가 아니고 click을 삼키지 않는다', () => {
  const { g, log } = setup()
  g.down({ x: 0, y: 0 }, false)
  vi.advanceTimersByTime(LONG_PRESS_MS - 1)
  g.up({ x: 0, y: 0 })
  vi.advanceTimersByTime(LONG_PRESS_MS)
  expect(log).toEqual([])
  expect(g.takeClick()).toBe(false)
})

test('180ms 누르면 마지막 위치에서 시작하고, 놓은 뒤 click 한 번을 삼킨다', () => {
  const { g, log } = setup()
  g.down({ x: 0, y: 0 }, false)
  g.move({ x: 3, y: 4 }) // 10px 안 — 기다린다
  vi.advanceTimersByTime(LONG_PRESS_MS)
  g.move({ x: 300, y: 4 })
  g.up({ x: 310, y: 5 })
  expect(log).toEqual(['begin 3,4', 'move 300,4', 'end 310,5'])
  expect(g.active).toBe(false)
  expect(g.takeClick()).toBe(true)
  expect(g.takeClick()).toBe(false)
})

test('터치는 시작 전에 10px 넘게 움직이면 스크롤에 양보, 마우스는 기다린다', () => {
  const { g, log } = setup()
  g.down({ x: 0, y: 0 }, false)
  g.move({ x: 0, y: 11 })
  vi.advanceTimersByTime(LONG_PRESS_MS)
  expect(log).toEqual([])

  g.down({ x: 0, y: 0 }, true)
  g.move({ x: 0, y: 50 })
  vi.advanceTimersByTime(LONG_PRESS_MS)
  expect(log).toEqual(['begin 0,50'])
})

test('pointercancel = 놓은 위치 없음, 다음 누름은 삼킬 click을 지운다', () => {
  const { g, log } = setup()
  g.down({ x: 0, y: 0 }, false)
  vi.advanceTimersByTime(LONG_PRESS_MS)
  g.cancel()
  expect(log).toEqual(['begin 0,0', 'cancel'])
  // 놓은 곳이 셀 밖이라 click이 셀에 안 왔어도 다음 클릭은 살아 있어야 한다
  g.down({ x: 0, y: 0 }, false)
  g.up({ x: 0, y: 0 })
  expect(g.takeClick()).toBe(false)
})

test('카드 폭: 폰 세로 2열, 그 외 3열, 소수 그대로', () => {
  expect(pickCardWidth(358)).toEqual({ columns: 2, width: (358 - 8) / 2 })
  expect(pickCardWidth(438)).toEqual({ columns: 3, width: (438 - 16) / 3 })
  expect(pickCardWidth(100).width).toBe(72)
  expect(pickCardWidth(800).columns).toBe(5) // 넓으면 카드를 키우지 않고 열을 늘린다
  expect(pickCardWidth(1100).columns).toBe(7)
})
