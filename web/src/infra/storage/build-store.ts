// 빌드 저장소(storage.md §2.3, RN build-storage.ts) — kv 위의 캐시 + 구독. localStorage라 전부 동기다.
// 웹 규칙: 쓰기 전엔 항상 디스크를 다시 읽고(다른 탭이 썼을 수 있다), 다른 탭이 바꾸면(storage 이벤트) 다시 불러온다.
import { useSyncExternalStore } from 'react'
import { BUILDS_KEY, generateBuildId, parseBuilds, sortBuildsDesc, type NewBuild, type SavedBuild } from '../../core/storage/builds.ts'
import { kv as defaultKv, type Kv } from '../kv.ts'

export type BuildStore = ReturnType<typeof createBuildStore>

export function createBuildStore(kv: Kv, now: () => number = Date.now, random: () => number = Math.random) {
  /** null = 아직 읽기 전. 항상 최신순 */
  let cache: SavedBuild[] | null = null
  /** 저장소를 못 읽어 빈 목록으로 폴백한 상태. 이대로 쓰면 디스크의 빌드를 통째로 덮어쓴다 */
  let readFailed = false
  const listeners = new Set<() => void>()
  let offStorage: (() => void) | null = null
  const emit = () => listeners.forEach((l) => l())

  function load(): SavedBuild[] {
    const r = kv.get(BUILDS_KEY)
    // 깨진 JSON은 readFailed가 아니다 — parseBuilds가 삼키고 다음 저장이 덮어쓴다
    cache = r.ok ? sortBuildsDesc(parseBuilds(r.value)) : []
    readFailed = !r.ok
    return cache
  }

  function list(): SavedBuild[] {
    if (cache) return cache
    load()
    emit()
    return cache!
  }

  function reload(): SavedBuild[] {
    cache = null
    return list()
  }

  /** 쓰기 직전 목록 — 항상 다시 읽는다. 못 읽으면 던진다(빈 목록 + 1개로 디스크를 덮어쓰지 않게) */
  function readForWrite(): SavedBuild[] {
    const builds = reload()
    if (readFailed) throw new Error('build storage unreadable')
    return builds
  }

  /** 캐시를 먼저 바꾸고 알린 뒤 쓴다. 쓰기가 실패하면 캐시를 되돌리고 알린 뒤 던진다(유령 빌드·되살아나는 빌드 방지) */
  function commit(next: SavedBuild[], before: SavedBuild[]) {
    cache = next
    emit()
    const r = kv.set(BUILDS_KEY, JSON.stringify(next))
    if (!r.ok) {
      cache = before
      emit()
      throw r.error
    }
  }

  return {
    list,
    reload,
    get: (id: string): SavedBuild | null => list().find((b) => b.id === id) ?? null,
    /** 저장하고 만든 빌드를 돌려준다. 실패하면 던진다(호출부가 저장 실패를 알린다) */
    save(input: NewBuild): SavedBuild {
      const t = now()
      const build: SavedBuild = { ...input, id: generateBuildId(t, random), createdAt: new Date(t).toISOString() }
      const before = readForWrite()
      commit(sortBuildsDesc([build, ...before]), before)
      return build
    },
    remove(id: string): void {
      const before = readForWrite()
      commit(
        before.filter((b) => b.id !== id),
        before,
      )
    },
    /** useSyncExternalStore용 스냅샷. 처음 부르면 알리지 않고 읽는다(렌더 중 emit 금지). 참조는 바뀔 때만 바뀐다 */
    getSnapshot: (): SavedBuild[] => cache ?? load(),
    /** 첫 구독자가 생기면 다른 탭의 변경(storage 이벤트)도 따라간다 */
    subscribe(listener: () => void): () => void {
      listeners.add(listener)
      offStorage ??= kv.subscribe(BUILDS_KEY, reload)
      return () => {
        listeners.delete(listener)
        if (listeners.size === 0) {
          offStorage?.()
          offStorage = null
        }
      }
    },
    get readFailed() {
      return readFailed
    },
  }
}

/** 앱 전체가 쓰는 인스턴스 */
export const buildStore = createBuildStore(defaultKv)

export const listBuilds = () => buildStore.list()
export const getBuild = (id: string) => buildStore.get(id)
export const saveBuild = (input: NewBuild) => buildStore.save(input)
export const removeBuild = (id: string) => buildStore.remove(id)
export const reloadBuilds = () => void buildStore.reload()

const serverBuilds = (): SavedBuild[] | null => null

/** 최신순 빌드 목록. 서버(프리렌더)·hydration 중엔 null */
export function useBuilds(): SavedBuild[] | null {
  return useSyncExternalStore(buildStore.subscribe, buildStore.getSnapshot, serverBuilds)
}
