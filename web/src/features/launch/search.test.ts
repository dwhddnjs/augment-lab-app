import { expect, it } from 'vitest'
import { parseLaunchSearch } from './search.ts'

it('launch: 모르는 모드·잘못된 헤드라이너는 버린다', () => {
  expect(parseLaunchSearch({ launch: 'aram', headliner: 'bees' })).toEqual({ launch: 'aram', headliner: 'bees' })
  expect(parseLaunchSearch({ launch: 'x', headliner: 3 })).toEqual({})
})
