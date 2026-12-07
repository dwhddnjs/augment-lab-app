import { expect, test } from 'vitest'
import { DRAFT_EVENT_IDS, HEADLINER_IDS } from '../../core/headliners/rules.ts'
import { LINEUP } from './HomePage.tsx'

test('home: 드래프트 이벤트 헤드라이너가 앞, 나머지가 뒤, 빠짐·중복 없음', () => {
  expect(LINEUP.slice(0, DRAFT_EVENT_IDS.length)).toEqual(HEADLINER_IDS.filter((id) => DRAFT_EVENT_IDS.includes(id)))
  expect(new Set(LINEUP).size).toBe(HEADLINER_IDS.length)
  expect(LINEUP.slice(DRAFT_EVENT_IDS.length).some((id) => DRAFT_EVENT_IDS.includes(id))).toBe(false)
})
