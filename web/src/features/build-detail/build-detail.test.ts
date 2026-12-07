import { expect, test } from 'vitest'
import { BANNER, bannerHeight, buildDate, COLLAPSE, headerFade } from './BuildDetailPage.tsx'

test('build-detail: 배너는 276에 걸쳐 300→0, 위로 당겨도 300을 넘지 않는다(확대 없음)', () => {
  expect(bannerHeight(-100)).toBe(BANNER)
  expect(bannerHeight(0)).toBe(BANNER)
  expect(bannerHeight(COLLAPSE / 2)).toBe(BANNER / 2)
  expect(bannerHeight(COLLAPSE)).toBe(0)
  expect(bannerHeight(999)).toBe(0)
})

test('build-detail: 머리 페이드 [124.2, 220.8] → [0, 1]', () => {
  expect(headerFade(124.2)).toBe(0)
  expect(headerFade(220.8)).toBeCloseTo(1)
  expect(headerFade(172.5)).toBeCloseTo(0.5)
})

test('build-detail: 날짜는 로케일 형식, 잘못된 값은 빈 문자열', () => {
  expect(buildDate('2026-11-27T10:00:00.000Z', 'en')).toBe('11/27/2026')
  expect(buildDate('nope', 'ko')).toBe('')
})
