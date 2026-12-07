import { beforeAll, expect, test } from 'vitest'
import { AramDraft } from '../../../core/aram/draft.ts'
import { gameData, loadGameData } from '../../../core/data/load.ts'
import { type HeadlinerId, seededRandom } from '../../../core/headliners/rules.ts'
import { parseAramSearch } from '../search.ts'
import { resolveChampionId, slotForKey } from './AramScreen.tsx'

beforeAll(() => loadGameData('ko'))

test('search: 헤드라이너는 아는 id만, seed는 정수만(빈 값 버림)', () => {
  expect(parseAramSearch({ champion: 'Ahri', headliner: 'kda', seed: 7 })).toEqual({ champion: 'Ahri', headliner: 'kda', seed: 7 })
  expect(parseAramSearch({ headliner: 'nope', seed: '' })).toEqual({})
  expect(parseAramSearch({ headliner: 42, seed: 'x' })).toEqual({})
})

test('?seed: 같은 시드·헤드라이너면 같은 판(카드·리롤·픽이 모두 같다)', () => {
  const pool = gameData('ko').augmentPool
  const play = (seed: number) => {
    const d = new AramDraft(pool, parseAramSearch({ headliner: 'heartsteel' }).headliner as HeadlinerId, seededRandom(seed))
    const log: string[] = []
    while (d.round < d.rounds) {
      log.push(d.currentCards.map((a) => a.id).join(','), String(d.slotStickers))
      d.reroll(0)
      log.push(d.currentCards[0]!.id)
      d.pick(1)
    }
    return log.concat(d.picked.map((a) => a.id))
  }
  expect(play(42)).toEqual(play(42))
  expect(play(42)).not.toEqual(play(43))
})

test('챔피언: id·소문자 slug 둘 다, 모르면 undefined', () => {
  expect(resolveChampionId(gameData('ko').championsById.keys(), 'ahri')).toBe('Ahri')
  expect(resolveChampionId(['Ahri', 'MonkeyKing'], 'MonkeyKing')).toBe('MonkeyKing')
  expect(resolveChampionId(['Ahri'], 'nobody')).toBeUndefined()
  expect(resolveChampionId(['Ahri'], undefined)).toBeUndefined()
})

test('키: 1~count만 슬롯', () => {
  expect(slotForKey('1', 3)).toBe(0)
  expect(slotForKey('3', 3)).toBe(2)
  expect(slotForKey('4', 3)).toBeNull()
  expect(slotForKey('4', 4)).toBe(3)
  expect(slotForKey('0', 3)).toBeNull()
  expect(slotForKey('a', 3)).toBeNull()
  expect(slotForKey('Escape', 3)).toBeNull()
})
