// localStorage 안전 래퍼 — 접근 거부(사파리 비공개 모드 등)·용량 초과를 삼키지 않고 결과로 돌려준다.
// 저장소(W-04)·설정(W-03)이 이 위에서 롤백·알림을 한다.
export type KvResult<T> = { ok: true; value: T } | { ok: false; error: unknown }

export type Kv = {
  get(key: string): KvResult<string | null>
  set(key: string, value: string): KvResult<void>
  remove(key: string): KvResult<void>
  /** 다른 탭이 같은 키를 바꾸면 알린다(storage 이벤트). 해제 함수를 돌려준다 */
  subscribe(key: string, onChange: () => void): () => void
}

type StorageLike = Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>

function attempt<T>(fn: () => T): KvResult<T> {
  try {
    return { ok: true, value: fn() }
  } catch (error) {
    return { ok: false, error }
  }
}

export function createKv(storage: () => StorageLike | undefined, events?: Pick<Window, 'addEventListener' | 'removeEventListener'>): Kv {
  const need = () => {
    const s = storage()
    if (!s) throw new Error('storage unavailable')
    return s
  }
  return {
    get: (key) => attempt(() => need().getItem(key)),
    set: (key, value) => attempt(() => need().setItem(key, value)),
    remove: (key) => attempt(() => need().removeItem(key)),
    subscribe(key, onChange) {
      if (!events) return () => {}
      const h = (e: Event) => {
        const k = (e as StorageEvent).key
        if (k === key || k === null) onChange() // null = 다른 탭이 clear()
      }
      events.addEventListener('storage', h)
      return () => events.removeEventListener('storage', h)
    },
  }
}

const inBrowser = typeof window !== 'undefined'

/** 앱 전체가 쓰는 인스턴스. 서버(프리렌더)에서는 모든 호출이 { ok: false } */
export const kv: Kv = createKv(() => (inBrowser ? window.localStorage : undefined), inBrowser ? window : undefined)
