import { expect, it } from 'vitest'
import { parseCustomSearch } from './search.ts'

it('custom: 챔피언은 비어 있지 않은 문자열만', () => {
  expect(parseCustomSearch({ champion: 'Ahri' })).toEqual({ champion: 'Ahri' })
  expect(parseCustomSearch({ champion: ['a'] })).toEqual({})
})
