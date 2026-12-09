import { describe, expect, it } from 'vitest'
import type { Kv } from '../kv.ts'
import { createKv } from '../kv.ts'
import { createBuildStore } from './build-store.ts'

const KEY = 'builds:v1'
const draft = { mode: 'aram' as const, championId: 'Garen', augmentIds: ['a1'], itemIds: ['i1'] }

function setup(initial: Record<string, string> = {}) {
  const disk = new Map(Object.entries(initial))
  const fail = { read: false, write: false }
  const handlers = new Set<(e: Event) => void>()
  const events = {
    addEventListener: (_: string, h: (e: Event) => void) => void handlers.add(h),
    removeEventListener: (_: string, h: (e: Event) => void) => void handlers.delete(h),
  } as unknown as Pick<Window, 'addEventListener' | 'removeEventListener'>
  const kv: Kv = createKv(
    () => ({
      getItem: (k) => {
        if (fail.read) throw new Error('locked')
        return disk.get(k) ?? null
      },
      setItem: (k, v) => {
        if (fail.write) throw new DOMException('full', 'QuotaExceededError')
        disk.set(k, v)
      },
      removeItem: (k) => void disk.delete(k),
    }),
    events,
  )
  let t = 1_787_184_000_000
  const store = createBuildStore(kv, () => (t += 1000))
  const onDisk = () => JSON.parse(disk.get(KEY) ?? '[]') as { id: string }[]
  const otherTab = (value: string) => {
    disk.set(KEY, value)
    handlers.forEach((h) => h({ key: KEY } as unknown as Event))
  }
  return { disk, fail, store, onDisk, otherTab, handlers }
}

describe('빌드 저장소', () => {
  it('저장·삭제 실패는 던지고 캐시를 되돌린다 — 디스크 불변', () => {
    const { fail, store, onDisk } = setup()
    const first = store.save(draft)
    expect(first.createdAt).toBe('2026-08-20T00:00:01.000Z')
    expect(store.list()).toHaveLength(1)
    expect(onDisk()).toHaveLength(1)

    fail.write = true
    let seen = -1
    const off = store.subscribe(() => (seen = store.getSnapshot().length))
    expect(() => store.save(draft)).toThrow('full')
    expect(seen).toBe(1)
    expect(store.list()).toHaveLength(1)
    expect(() => store.remove(first.id)).toThrow('full')
    expect(store.list()).toHaveLength(1)
    expect(onDisk()).toHaveLength(1)
    off()

    fail.write = false
    store.remove(first.id)
    expect(store.list()).toHaveLength(0)
    expect(onDisk()).toHaveLength(0)
  })

  it('읽기 실패면 readFailed·빈 목록, 쓰기는 디스크를 덮어쓰지 않고 던진다', () => {
    const { disk, fail, store } = setup({ [KEY]: JSON.stringify([{ ...draft, id: 'keep', createdAt: 'x' }]) })
    fail.read = true
    expect(store.list()).toEqual([])
    expect(store.readFailed).toBe(true)
    expect(() => store.save(draft)).toThrow('build storage unreadable')
    expect(JSON.parse(disk.get(KEY)!)).toHaveLength(1)
    // 다시 읽을 수 있게 되면 쓰기 전 재읽기가 살려 낸다
    fail.read = false
    store.save(draft)
    expect(store.readFailed).toBe(false)
    expect(store.list().map((b) => b.id)).toContain('keep')
  })

  it('깨진 JSON은 readFailed가 아니고 다음 저장이 덮어쓴다', () => {
    const { store, onDisk } = setup({ [KEY]: '{oops' })
    expect(store.list()).toEqual([])
    expect(store.readFailed).toBe(false)
    store.save(draft)
    expect(onDisk()).toHaveLength(1)
  })

  it('쓰기 전에 다시 읽는다 — 다른 탭이 쓴 빌드를 지우지 않는다', () => {
    const { disk, store, onDisk } = setup()
    store.save(draft)
    disk.set(KEY, JSON.stringify([...onDisk(), { ...draft, id: 'other-tab', createdAt: '2026-01-01T00:00:00.000Z' }]))
    store.save(draft)
    expect(onDisk().map((b) => b.id)).toContain('other-tab')
    expect(onDisk()).toHaveLength(3)
  })

  it('다른 탭이 바꾸면(storage 이벤트) 다시 불러오고 알린다. 구독자가 없으면 리스너를 뗀다', () => {
    const { store, otherTab, handlers } = setup()
    expect(store.getSnapshot()).toEqual([])
    let calls = 0
    const off = store.subscribe(() => calls++)
    const off2 = store.subscribe(() => {})
    expect(handlers.size).toBe(1)
    otherTab(JSON.stringify([{ ...draft, id: 'x', createdAt: 'z' }]))
    expect(calls).toBeGreaterThan(0)
    expect(store.getSnapshot().map((b) => b.id)).toEqual(['x'])
    off()
    off2()
    expect(handlers.size).toBe(0)
  })

  it('스냅샷은 바뀔 때만 참조가 바뀐다', () => {
    const { store } = setup()
    const a = store.getSnapshot()
    expect(store.getSnapshot()).toBe(a)
    store.save(draft)
    expect(store.getSnapshot()).not.toBe(a)
  })

  it('정리 규칙(arena 제거·classic→aram)이 다음 저장 뒤에도 살아남는다, 헤드라이너 왕복', () => {
    const { store, onDisk } = setup({
      [KEY]: JSON.stringify([
        { ...draft, id: 'arena', mode: 'arena', createdAt: '2026-08-01T00:00:00.000Z' },
        { ...draft, id: 'classic', mode: 'classic', createdAt: '2026-08-03T00:00:00.000Z' },
        { ...draft, id: 'keep', createdAt: '2026-08-02T00:00:00.000Z' },
      ]),
    })
    expect(store.list().map((b) => [b.id, b.mode])).toEqual([
      ['classic', 'aram'],
      ['keep', 'aram'],
    ])
    const headliner = { id: 'pentakill', skills: ['q' as const, 'r' as const], stickers: [] }
    const saved = store.save({ ...draft, headliner })
    expect(onDisk()).toHaveLength(3)
    store.reload()
    expect(store.get(saved.id)?.headliner).toEqual(headliner)
    expect(store.list()[0]?.id).toBe(saved.id)
  })

  it('corrupt — 깨진 JSON·배열 아님만, 빈 배열·없음은 아니다', () => {
    const check = (init: Record<string, string>) => {
      const { store } = setup(init)
      store.reload()
      return store.corrupt
    }
    expect(check({ [KEY]: '{깨짐' })).toBe(true)
    expect(check({ [KEY]: '{"a":1}' })).toBe(true)
    expect(check({ [KEY]: '[]' })).toBe(false)
    expect(check({})).toBe(false)
  })

  it('merge — 서버 빌드를 id·createdAt 그대로 넣고 dels를 빼고 최신순, 있던 건 건너뛴다', () => {
    const { store, onDisk } = setup()
    const mine = store.save(draft)
    const remote = { ...draft, id: 'r1', createdAt: '2030-01-01T00:00:00.000Z' }
    const old = { ...draft, id: 'r0', createdAt: '2020-01-01T00:00:00.000Z' }
    store.merge([old, remote, { ...mine, championId: 'Other' }], [])
    expect(onDisk().map((b) => b.id)).toEqual(['r1', mine.id, 'r0'])
    expect(store.get(mine.id)?.championId).toBe('Garen')
    store.merge([], ['r1', 'nope'])
    expect(onDisk().map((b) => b.id)).toEqual([mine.id, 'r0'])
  })

  it('merge — 바뀔 게 없으면 쓰지 않고(쓰기 실패여도 조용), 쓰기 실패는 되돌리고 던진다', () => {
    const { store, fail, disk } = setup()
    const mine = store.save(draft)
    const before = disk.get(KEY)
    fail.write = true
    expect(() => store.merge([mine], ['nope'])).not.toThrow()
    expect(() => store.merge([{ ...draft, id: 'r1', createdAt: '2030-01-01T00:00:00.000Z' }], [])).toThrow()
    expect(disk.get(KEY)).toBe(before)
    expect(store.get('r1')).toBeNull()
  })
})
