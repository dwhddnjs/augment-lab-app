import { expect, it } from 'vitest'
import { parseLaunchSearch } from './search.ts'

it('launch: 모르는 모드·잘못된 헤드라이너는 버린다', () => {
  expect(parseLaunchSearch({ launch: 'aram', headliner: 'bees' })).toEqual({ launch: 'aram', headliner: 'bees' })
  expect(parseLaunchSearch({ launch: 'x', headliner: 3 })).toEqual({})
})

it('launch: 배열·빈 문자열은 버리고 다른 키는 남기지 않는다', () => {
  expect(parseLaunchSearch({ launch: ['aram'], headliner: '' })).toEqual({})
  expect(parseLaunchSearch({ launch: 'custom', champion: 'Ahri' })).toEqual({ launch: 'custom' })
  expect(parseLaunchSearch({ launch: 'mode' })).toEqual({ launch: 'mode' })
})
