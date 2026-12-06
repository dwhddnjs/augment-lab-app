import { describe, expect, it } from 'vitest'
import { generateBuildId, parseBuilds, sortBuildsDesc } from './builds.ts'

const draft = { championId: 'Garen', augmentIds: ['a1'], itemIds: ['i1'] }
const ids = (raw: unknown) => parseBuilds(JSON.stringify(raw)).map((b) => [b.id, b.mode])

describe('parseBuilds', () => {
  it('raw가 없음·빈 값·깨진 JSON·배열 아님이면 []', () => {
    for (const raw of [null, undefined, '', '{oops', '{"a":1}', '5', 'null']) expect(parseBuilds(raw)).toEqual([])
  })

  it('항목 단위로 거른다 — null·객체 아님·날짜 없음·모르는 모드·arena만 빠진다', () => {
    expect(
      ids([
        null,
        3,
        'x',
        { ...draft, id: 'no-date' },
        { ...draft, id: 'arena', mode: 'arena', createdAt: '2026-08-01T00:00:00.000Z' },
        { ...draft, id: 'future', mode: 'swarm', createdAt: '2026-08-03T00:00:00.000Z' },
        { ...draft, id: 'classic', mode: 'classic', createdAt: '2026-08-03T00:00:00.000Z' },
        { ...draft, id: 'legacy', createdAt: '2026-08-04T00:00:00.000Z' },
        { ...draft, id: 'empty-mode', mode: '', createdAt: '2026-08-04T00:00:00.000Z' },
        { ...draft, id: 7, createdAt: '2026-08-04T00:00:00.000Z' },
        { ...draft, id: 'no-champ', championId: null, createdAt: '2026-08-04T00:00:00.000Z' },
        { ...draft, id: 'no-aug', augmentIds: 'a', createdAt: '2026-08-04T00:00:00.000Z' },
        { ...draft, id: 'no-items', itemIds: undefined, createdAt: '2026-08-04T00:00:00.000Z' },
      ]),
    ).toEqual([
      ['classic', 'aram'],
      ['legacy', 'aram'],
      ['empty-mode', 'aram'],
    ])
  })

  it('헤드라이너·custom·transmutedIds 정리, 모르는 필드·모르는 헤드라이너는 보존, 빈 선택 필드는 키째 뺀다', () => {
    const [a, b] = parseBuilds(
      JSON.stringify([
        { ...draft, id: 'a', createdAt: 'x', note: 'future', custom: true, transmutedIds: ['t', 1, null], headliner: { id: 'future-hl', skills: ['q', 'x', 'r'], stickers: ['s', 2] } },
        { ...draft, id: 'b', createdAt: 'y', custom: 'yes', transmutedIds: 'nope', headliner: { id: 5 } },
      ]),
    )
    expect(a).toEqual({ ...draft, id: 'a', mode: 'aram', createdAt: 'x', note: 'future', custom: true, transmutedIds: ['t'], headliner: { id: 'future-hl', skills: ['q', 'r'], stickers: ['s'] } })
    expect(b).toEqual({ ...draft, id: 'b', mode: 'aram', createdAt: 'y' })
    expect(Object.keys(b!)).not.toContain('headliner')
  })

  it('원소 타입은 보지 않는다(augmentIds·itemIds)', () => {
    expect(parseBuilds(JSON.stringify([{ id: 'a', championId: 'c', createdAt: 'x', augmentIds: [1], itemIds: [null] }]))).toHaveLength(1)
  })
})

describe('정렬·id', () => {
  it('createdAt 내림차순', () => {
    const b = (id: string, createdAt: string) => ({ ...draft, mode: 'aram' as const, id, createdAt })
    expect(sortBuildsDesc([b('1', '2026-08-01T00:00:00.000Z'), b('3', '2026-08-03T00:00:00.000Z'), b('2', '2026-08-02T00:00:00.000Z')]).map((x) => x.id)).toEqual(['3', '2', '1'])
  })

  it('id = 시각 36진 + 난수 6자', () => {
    expect(generateBuildId(1_787_184_000_000, () => 0.123456789)).toBe(`${(1_787_184_000_000).toString(36)}-${(0.123456789).toString(36).slice(2, 8)}`)
    expect(generateBuildId()).toMatch(/^[0-9a-z]+-[0-9a-z]{1,6}$/)
  })
})
