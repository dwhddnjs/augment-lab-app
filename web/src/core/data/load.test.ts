import { describe, expect, it } from 'vitest'
import { gameData, loadGameData } from './load.ts'
import { localeParam, toLocale } from './locale.ts'
import { resolveIds, sampleDistinct } from './arrays.ts'

describe('로케일', () => {
  it('en만 영어, 나머지는 한국어', () => {
    expect(toLocale('en')).toBe('en')
    expect(toLocale(undefined)).toBe('ko')
    expect(toLocale('ko')).toBe('ko')
    expect(localeParam('ko')).toBeUndefined()
    expect(localeParam('en')).toBe('en')
  })
})

describe('loadGameData', () => {
  it('불러오기 전 동기 읽기는 던진다', () => {
    expect(() => gameData('en')).toThrow()
  })
  it('로케일 청크와 공용 데이터를 합친다', async () => {
    const ko = await loadGameData('ko')
    expect(gameData('ko')).toBe(ko)
    expect(ko.locale).toBe('ko')
    expect(ko.version.patch).toMatch(/^\d+\.\d+$/)
    expect(Array.isArray(ko.augments)).toBe(true)
    expect(await loadGameData('ko')).toBe(ko)
  })
})

describe('파생 인덱스', () => {
  it('증강 풀 = modes에 aram, 아이템 풀 = aram-item-ids(items 순서)', async () => {
    const d = await loadGameData('en')
    expect(d.augmentPool.map((a) => a.id)).toEqual(d.augments.filter((a) => a.modes.includes('aram')).map((a) => a.id))
    expect(d.augmentPool.length).toBeLessThan(d.augments.length)
    const ids = new Set(d.aramItemIds)
    expect(d.itemPool.map((i) => i.id)).toEqual(d.items.map((i) => i.id).filter((id) => ids.has(id)))
    expect(d.itemPool.length).toBe(ids.size)
  })
  it('id·key 사전', async () => {
    const d = await loadGameData('ko')
    const aatrox = d.championsById.get('Aatrox')
    expect(aatrox?.key).toBe('266')
    expect(d.championsByKey.get('266')).toBe(aatrox)
    expect(d.augmentsById.size).toBe(d.augments.length)
    expect(d.itemsById.get('3153')?.id).toBe('3153')
    expect(d.tierItemsById.size).toBe(d.tierlistItems.length)
  })
})

describe('arrays', () => {
  const pool = [{ id: 'a' }, { id: 'b' }, { id: 'c' }]
  it('resolveIds는 모르는 id를 버린다', () => {
    const table = new Map(pool.map((x) => [x.id, x]))
    expect(resolveIds(['c', 'zz', 'a'], table)).toEqual([{ id: 'c' }, { id: 'a' }])
    expect(resolveIds(undefined, table)).toEqual([])
  })
  it('sampleDistinct는 used를 건너뛰고 채운다', () => {
    const used = new Set(['a'])
    const got = sampleDistinct(pool, 5, used, () => 0)
    expect(got.map((x) => x.id)).toEqual(['b', 'c'])
    expect([...used]).toEqual(['a', 'b', 'c'])
  })
})
