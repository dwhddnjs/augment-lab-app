import { expect, test } from 'vitest'
import { buildPayload, parseItemsState, toggleItem } from './state.ts'

test('깨진 state → 빈 배열·헤드라이너 없음', () => {
  for (const raw of [undefined, null, 'x', 3, {}, { champion: 1, picked: 'a', transmuted: {}, headliner: 'kda' }]) {
    expect(parseItemsState(raw)).toEqual({ championId: '', augmentIds: [], transmutedIds: [], headliner: undefined })
  }
})

test('state: 문자열만, transmuted는 picked 안의 것만, 헤드라이너는 parseBuildHeadliner', () => {
  const s = parseItemsState({ champion: 'Garen', picked: ['a', 2, 'b'], transmuted: ['b', 'z'], headliner: { id: 'pentakill', skills: ['q', 'x'] } })
  expect(s).toEqual({ championId: 'Garen', augmentIds: ['a', 'b'], transmutedIds: ['b'], headliner: { id: 'pentakill', skills: ['q'], stickers: [] } })
  expect(buildPayload(s, [])).toEqual({ mode: 'aram', championId: 'Garen', augmentIds: ['a', 'b'], transmutedIds: ['b'], itemIds: [], headliner: s.headliner })
})

test('토글: 담기·빼기, 6개면 더 안 담는다', () => {
  expect(toggleItem([], '1')).toEqual(['1'])
  expect(toggleItem(['1', '2'], '1')).toEqual(['2'])
  const full = ['1', '2', '3', '4', '5', '6']
  expect(toggleItem(full, '7')).toEqual(full)
  expect(toggleItem(full, '3')).toEqual(['1', '2', '4', '5', '6'])
})
