import { expect, it } from 'vitest'
import { parseCustomSearch } from './search.ts'

it('custom: 챔피언은 비어 있지 않은 문자열만', () => {
  expect(parseCustomSearch({ champion: 'Ahri' })).toEqual({ champion: 'Ahri' })
  expect(parseCustomSearch({ champion: ['a'] })).toEqual({})
  expect(parseCustomSearch({ champion: '' })).toEqual({})
  expect(parseCustomSearch({ champion: 42 })).toEqual({})
  expect(parseCustomSearch({})).toEqual({})
})

it('custom: 모르는 id도 그대로 넘긴다(챔피언 없음은 화면이 다룬다), 다른 키는 버린다', () => {
  expect(parseCustomSearch({ champion: 'NotAChampion', extra: 'x' })).toEqual({ champion: 'NotAChampion' })
})
