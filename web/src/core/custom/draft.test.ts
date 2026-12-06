// iOS CustomDraftTests를 옮겼다. 정렬·필터 해시는 RN use-custom-draft.ts 식을 돌려 뽑은 값(id를 ","로 이은 SHA-256 앞 16자).
// 데이터가 바뀌면 같은 식으로 다시 뽑는다. 증강 정원만 최신 네이티브 값 6.
import { createHash } from 'node:crypto'
import { describe, expect, it } from 'vitest'
import { loadGameData } from '../data/load.ts'
import type { AugmentRarity } from '../data/models.ts'
import { CustomDraft, type CustomSortKey } from './draft.ts'

const ko = await loadGameData('ko')
const en = await loadGameData('en')
const digest = (ids: string[]) => createHash('sha256').update(ids.join(',')).digest('hex').slice(0, 16)
const draft = (data = ko) => new CustomDraft(data, data.champions[0]!.id)

describe('증강 목록 정렬 (RN 골든)', () => {
  it.each<[string, CustomSortKey, AugmentRarity | null, string, number, string, string]>([
    ['ko', 'name', null, '', 233, '01fe824cb23abbbb', 'tripleshot'],
    ['ko', 'rarity', null, '', 233, '5d17fa165776c8ca', 'tripleshot'],
    ['ko', 'name', 'gold', 'ㄱ', 35, '4603002f5e103bc0', 'pursuit-of-haste'],
    ['en', 'name', null, '', 233, '92626f19ad1162cf', 'adapt'],
    ['en', 'rarity', null, '', 233, '66ecc4370cfa42c7', 'archmage'],
    ['en', 'name', 'gold', 'b', 23, '074f8155ab638147', 'bees'],
  ])('%s · %s · %s · "%s"', (locale, sort, tier, query, count, hash, first) => {
    const d = draft(locale === 'ko' ? ko : en)
    Object.assign(d, { sort, tier, query })
    const ids = d.list.map((a) => a.id)
    expect(ids.length).toBe(count)
    expect(ids[0]).toBe(first)
    expect(digest(ids)).toBe(hash)
  })

  it('기본 정렬은 풀 순서 그대로', () => {
    expect(draft().list.map((a) => a.id)).toEqual(ko.augmentPool.map((a) => a.id))
  })
})

it.each([
  ['ko', 'ㄱ', 8, 'b19d88daa3b2e6cf'],
  ['en', 'a', 17, '8f0276bde88c00aa'],
] as const)('아이템 목록 %s "%s" (RN 골든, 정렬 안 탐)', (locale, query, count, hash) => {
  const d = draft(locale === 'ko' ? ko : en)
  Object.assign(d, { itemFilter: 'tank', query, sort: 'name' })
  const ids = d.itemList.map((it) => it.id)
  expect(ids.length).toBe(count)
  expect(digest(ids)).toBe(hash)
  expect(draft().itemList.length).toBe(111) // 기본 필터 = 전체
})

it('toggleTarget은 뒤집고 검색어를 비운다', () => {
  const d = draft()
  d.query = 'ㄱ'
  d.toggleTarget()
  expect([d.target, d.query]).toEqual(['item', ''])
  d.toggleTarget()
  expect(d.target).toBe('augment')
})

it('연타해도 중복·정원(증강 6·아이템 6)이 정확하다', () => {
  const d = draft()
  const pool = ko.augmentPool
  expect([d.add(pool[0]!), d.add(pool[0]!), d.add(pool[0]!)]).toEqual(['added', 'duplicate', 'duplicate'])
  expect(pool.slice(1, 8).map((a) => d.add(a))).toEqual(['added', 'added', 'added', 'added', 'added', 'full', 'full'])
  expect(d.picked.map((a) => a.id)).toEqual(pool.slice(0, 6).map((a) => a.id))
  expect(d.add(pool[2]!)).toBe('duplicate') // 가득 차도 중복이 먼저

  const items = ko.itemPool
  expect([d.addItem(items[0]!), d.addItem(items[0]!)]).toEqual(['added', 'duplicate'])
  expect(items.slice(1, 8).map((it) => d.addItem(it))).toEqual(['added', 'added', 'added', 'added', 'added', 'full', 'full'])
  expect(new Set(d.itemIds).size).toBe(6)
})

it('빼기·초기화, 바뀐 배열은 새 배열', () => {
  const d = draft()
  const pool = ko.augmentPool
  const items = ko.itemPool
  pool.slice(0, 3).forEach((a) => d.add(a))
  items.slice(0, 2).forEach((it) => d.addItem(it))
  const before = d.picked
  d.remove(pool[1]!.id)
  d.removeItem(items[0]!.id)
  expect(d.picked).not.toBe(before)
  expect(d.picked.map((a) => a.id)).toEqual([pool[0]!.id, pool[2]!.id])
  expect(d.items.map((it) => it.id)).toEqual([items[1]!.id])
  expect(d.add(pool[1]!)).toBe('added') // 뺀 것은 다시 담을 수 있다
  d.clear()
  expect([d.picked, d.items]).toEqual([[], []])
})

it('챔피언을 바꿔도 담은 것은 유지', () => {
  const d = draft()
  d.add(ko.augmentPool[0]!)
  d.championId = ko.champions[1]!.id
  expect(d.picked.length).toBe(1)
  expect(d.champion?.id).toBe(ko.champions[1]!.id)
})

it('savePayload — saveBuild(NewBuild)에 그대로 넘긴다', () => {
  const d = draft()
  expect(d.savePayload).toBeNull() // 아무것도 안 담음
  d.addItem(ko.itemPool[0]!)
  expect(d.savePayload).toEqual({ mode: 'aram', custom: true, championId: ko.champions[0]!.id, augmentIds: [], itemIds: [ko.itemPool[0]!.id] })
  d.add(ko.augmentPool[3]!)
  d.add(ko.augmentPool[1]!)
  expect(d.savePayload?.augmentIds).toEqual([ko.augmentPool[3]!.id, ko.augmentPool[1]!.id]) // 담은 순서
  d.championId = 'no-such-champion'
  expect(d.champion).toBeUndefined()
  expect(d.savePayload).toBeNull()
})
