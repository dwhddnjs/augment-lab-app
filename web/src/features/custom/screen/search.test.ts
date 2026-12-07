// search.ts 방어 파싱 보강(기존 ../search.test.ts는 owns 밖이라 여기 둔다)
import { expect, it } from 'vitest'
import { parseCustomSearch } from '../search.ts'

it('custom: 빈 문자열·숫자·없음은 챔피언 없음', () => {
  expect(parseCustomSearch({ champion: '' })).toEqual({})
  expect(parseCustomSearch({ champion: 42 })).toEqual({})
  expect(parseCustomSearch({})).toEqual({})
})

it('custom: 모르는 id도 그대로 넘긴다(챔피언 없음은 화면이 다룬다), 다른 키는 버린다', () => {
  expect(parseCustomSearch({ champion: 'NotAChampion', extra: 'x' })).toEqual({ champion: 'NotAChampion' })
})
