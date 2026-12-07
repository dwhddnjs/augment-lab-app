import { expect, it } from 'vitest'
import { parseAramSearch } from './search.ts'

it('aram: seed는 안전한 정수만, 빈 문자열은 버린다', () => {
  expect(parseAramSearch({ champion: 'Yasuo', seed: '42' })).toEqual({ champion: 'Yasuo', seed: 42 })
  expect(parseAramSearch({ seed: '1.5' })).toEqual({})
  expect(parseAramSearch({ seed: 'abc', champion: '' })).toEqual({})
})
