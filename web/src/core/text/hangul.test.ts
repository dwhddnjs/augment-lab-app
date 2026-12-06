// 골든 값은 iOS TextTests.choseongSearch(RN hangul.ts 실행 결과)와 같다.
import { expect, it } from 'vitest'
import { matchName } from './hangul.ts'

it.each([
  ['아트록스', 'ㅇㅌㄹㅅ', true],
  ['아트록스', 'ㅇㅌ', true],
  ['아트록스', '아ㅌ', false],
  ['Aatrox', 'AAT', true],
  ['아트록스', '  트록 ', true],
  ['아트록스', '', true],
  ['아트록스', 'ㅇ ㅌ', false],
  ["Kai'Sa", "kai'", true],
  ['카이사', 'ㅋㅇㅅ ', true],
  ['쉔', 'ㅅ', true],
  ['럭스', 'ㄹㅅ', true],
  ['럭스', 'ㄹㄱ', false],
] as const)('matchName(%s, %j) = %s', (name, query, expected) => {
  expect(matchName(name, query)).toBe(expected)
})
