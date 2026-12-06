import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { parseBackup, serializeBackup } from '../../core/backup/backup.ts'
import { createKv } from '../kv.ts'
import { createBackup } from './backup.ts'
import { createBuildStore } from './build-store.ts'

const builds = JSON.stringify([
  { id: 'a', mode: 'aram', championId: 'Ahri', augmentIds: [], itemIds: [], createdAt: '2026-08-20T00:00:00.000Z' },
  { id: 'b', mode: 'aram', championId: 'Jinx', augmentIds: [], itemIds: [], createdAt: '2026-08-19T00:00:00.000Z' },
])

function setup(initial: Record<string, string>) {
  const disk = new Map(Object.entries(initial))
  const fail = { write: false }
  const kv = createKv(() => ({
    getItem: (k) => disk.get(k) ?? null,
    setItem: (k, v) => {
      if (fail.write) throw new DOMException('full', 'QuotaExceededError')
      disk.set(k, v)
    },
    removeItem: (k) => void disk.delete(k),
  }))
  const store = createBuildStore(kv)
  let reloaded = 0
  const backup = createBackup(kv, store, () => reloaded++)
  return { disk, fail, store, backup, reloads: () => reloaded }
}

describe('백업 적용·초기화·내보내기', () => {
  it('적용은 교체 — 파일 키 쓰기, 빠진 키 지우기, 저장소 다시 불러오기. 리뷰·프리웜 플래그는 그대로', () => {
    const { disk, store, backup, reloads } = setup({ 'builds:v1': '[]', 'theme:v1': 'light', 'locale:v1': 'ko', 'review:requested': '1' })
    expect(store.list()).toEqual([])
    backup.apply(parseBackup(serializeBackup({ 'builds:v1': builds, 'locale:v1': 'en' }, '')))
    expect(Object.fromEntries(disk)).toEqual({ 'builds:v1': builds, 'locale:v1': 'en', 'review:requested': '1' })
    expect(store.getSnapshot().map((b) => b.id)).toEqual(['a', 'b'])
    expect(reloads()).toBe(1)
  })

  it('쓰기 실패면 던지고 아무것도 지우지 않는다', () => {
    const { disk, fail, backup } = setup({ 'builds:v1': builds, 'theme:v1': 'light' })
    fail.write = true
    expect(() => backup.apply(parseBackup(serializeBackup({ 'locale:v1': 'en' }, '')))).toThrow('full')
    expect(Object.fromEntries(disk)).toEqual({ 'builds:v1': builds, 'theme:v1': 'light' })
  })

  it('초기화는 백업 키만 지운다', () => {
    const { disk, store, backup } = setup({ 'builds:v1': builds, 'theme:v1': 'light', 'review:requested': '1', 'prewarm:done:16.23.1': '1' })
    expect(store.list()).toHaveLength(2)
    backup.reset()
    expect(Object.fromEntries(disk)).toEqual({ 'review:requested': '1', 'prewarm:done:16.23.1': '1' })
    expect(store.getSnapshot()).toEqual([])
  })

  it('내보내기 — 빌드는 정리된 목록(아레나 제거·최신순), 저장된 적 없는 키는 빠진다', () => {
    const raw = JSON.stringify([
      { id: 'old', mode: 'aram', championId: 'A', augmentIds: [], itemIds: [], createdAt: '2026-08-01T00:00:00.000Z' },
      { id: 'arena', mode: 'arena', championId: 'A', augmentIds: [], itemIds: [], createdAt: '2026-08-03T00:00:00.000Z' },
      { id: 'new', mode: 'aram', championId: 'A', augmentIds: [], itemIds: [], createdAt: '2026-08-02T00:00:00.000Z' },
    ])
    const { backup } = setup({ 'builds:v1': raw, 'locale:v1': 'ko' })
    const file = parseBackup(backup.exportText(new Date(1_787_184_000_000)))
    expect(file.exportedAt).toBe('2026-08-20T00:00:00.000Z')
    expect(Object.keys(file.data)).toEqual(['builds:v1', 'locale:v1'])
    expect(JSON.parse(file.data['builds:v1']!).map((b: { id: string }) => b.id)).toEqual(['new', 'old'])
    expect(parseBackup(setup({}).backup.exportText()).data).toEqual({})
  })

  it.each(['ios.alab', 'android.alab'])('앱이 내보낸 %s를 복원하면 빌드 3개가 그대로 보이고, 다시 내보내도 같은 빌드다', (name) => {
    const text = readFileSync(new URL(`../../core/backup/fixtures/${name}`, import.meta.url), 'utf8')
    const { store, backup } = setup({ 'builds:v1': builds })
    const file = parseBackup(text)
    backup.apply(file)
    expect(store.getSnapshot().map((b) => b.championId)).toEqual(['Garen', 'Jinx', 'Ahri'])
    const again = parseBackup(backup.exportText(new Date(file.exportedAt)))
    const parsed = (f: typeof file) => ({ ...f, data: { ...f.data, 'builds:v1': JSON.parse(f.data['builds:v1']!) } })
    expect(parsed(again)).toEqual(parsed(file)) // iOS는 키 정렬 JSON이라 바이트 대신 값으로 비교
  })
})
