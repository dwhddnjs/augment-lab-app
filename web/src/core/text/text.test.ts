// 골든 값은 iOS TextTests(RN augment-text.ts·marked.ts를 tsx로 실행해 뽑은 값)와 같다.
import { describe, expect, it } from 'vitest'
import { gameData, loadGameData } from '../data/load.ts'
import { cleanAugmentDescription, fillFirst } from './augment-text.ts'
import { parseMarked, stripMarks } from './marked.ts'

describe('cleanAugmentDescription', () => {
  it.each([
    ['피해량 <scaleAD>@Dmg@</scaleAD> (%i:scaleAP%) 증가<br/>다음  줄<BR>  끝 .', '피해량 증가\n다음 줄\n 끝.'],
    ['power|ap 증가 ;red 효과 {{ tpl }} ( ) , 끝\n\n\n둘', 'power 증가 효과, 끝\n둘'],
    ['@ADAmp*100@% 증가 %i:scaleAD% 피해 \t\t 공백  .', '증가 피해 공백.'],
  ])('%j', (input, expected) => {
    expect(cleanAugmentDescription(input)).toBe(expected)
  })
})

describe('헤드라이너 표기', () => {
  it('parseMarked', () => {
    expect(parseMarked('[s]스킬[/s] [e]강화[/e]!')).toEqual([
      { text: '스킬', mark: 's' },
      { text: ' ' },
      { text: '강화', mark: 'e' },
      { text: '!' },
    ])
    expect(parseMarked('앞 [k]x[/k] 뒤')).toEqual([{ text: '앞 ' }, { text: 'x', mark: 'k' }, { text: ' 뒤' }])
    expect(parseMarked('[a]짝 [/b]안맞음')).toEqual([{ text: '[a]짝 [/b]안맞음' }])
    expect(parseMarked('')).toEqual([])
  })
  it('stripMarks', () => {
    expect(stripMarks('[e]강화[/e] [s]{spell}[/s] 스킬은 [h]체력 회복량[/h] 및 [b]보호막 흡수량[/b]이')).toBe(
      '강화 {spell} 스킬은 체력 회복량 및 보호막 흡수량이',
    )
  })
  it.each(['ko', 'en'] as const)('%s 데이터에 짝 안 맞는 표기가 없다', async (locale) => {
    await loadGameData(locale)
    const t = gameData(locale).headliners
    const texts = [t.skillTitle, t.skillBonus, t.skillBonusShort, ...Object.values(t.headliners).map((h) => h.description)]
    for (const s of texts) expect(stripMarks(s), s).not.toContain('[/')
  })
})

describe('fillFirst', () => {
  it('처음 한 번만 바꾼다', () => {
    expect(fillFirst('{n}개 · {n}개', '{n}', '3')).toBe('3개 · {n}개')
    expect(fillFirst('없음', '{n}', '3')).toBe('없음')
    expect(fillFirst('{n}', '{n}', '$&')).toBe('$&')
  })
})
