import { describe, expect, it } from 'vitest'
import { augmentDisplayName, CHAMPION_TAGS, championTagLabel, parseBuildHeadliner, type Augment } from './models.ts'

describe('parseBuildHeadliner', () => {
  it('객체가 아니거나 id가 문자열이 아니면 없음', () => {
    for (const raw of [null, undefined, 'kda', 3, [], {}, { id: 3 }]) expect(parseBuildHeadliner(raw)).toBeUndefined()
  })
  it('skills는 q/w/e/r만, stickers는 문자열만, 배열이 아니면 []', () => {
    expect(parseBuildHeadliner({ id: 'pentakill', skills: ['q', 'x', 'r', 1, 'q'], stickers: ['ad', 2, null, 'ad'] })).toEqual({
      id: 'pentakill',
      skills: ['q', 'r', 'q'],
      stickers: ['ad', 'ad'],
    })
    expect(parseBuildHeadliner({ id: 'kda', skills: 'q', stickers: {} })).toEqual({ id: 'kda', skills: [], stickers: [] })
  })
  it('모르는 헤드라이너 ID·스티커는 남긴다', () => {
    expect(parseBuildHeadliner({ id: 'future-x', stickers: ['future-sticker'] })).toEqual({
      id: 'future-x',
      skills: [],
      stickers: ['future-sticker'],
    })
  })
})

describe('표시 이름·역할', () => {
  const aug = { id: 'a', name: '증강' } as Augment
  it('전환 증강은 접두어', () => {
    expect(augmentDisplayName(aug, 'ko')).toBe('증강')
    expect(augmentDisplayName({ ...aug, transmuted: true }, 'ko')).toBe('전환: 증강')
    expect(augmentDisplayName({ ...aug, transmuted: true }, 'en')).toBe('Transmute: 증강')
  })
  it('역할 순서·라벨', () => {
    expect(CHAMPION_TAGS).toEqual(['Fighter', 'Assassin', 'Mage', 'Tank', 'Marksman', 'Support'])
    expect(championTagLabel('Marksman', 'ko')).toBe('원거리')
    expect(championTagLabel('Marksman', 'en')).toBe('Marksman')
    expect(championTagLabel('Unknown', 'ko')).toBe('Unknown')
  })
})
