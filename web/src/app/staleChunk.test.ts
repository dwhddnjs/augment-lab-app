import { expect, test } from 'vitest'
import { reloadOnStaleChunk } from './staleChunk.ts'

function fakeWindow(storage: Pick<Storage, 'getItem' | 'setItem'>) {
  const target = new EventTarget()
  let reloads = 0
  const win = {
    addEventListener: (type: string, fn: (e: Event) => void) => target.addEventListener(type, fn),
    sessionStorage: storage,
    location: { reload: () => void reloads++ },
  }
  /** 이벤트를 쏘고 preventDefault 여부를 돌려준다 */
  const fire = () => !target.dispatchEvent(new Event('vite:preloadError', { cancelable: true }))
  return { win, fire, reloads: () => reloads }
}

function memory() {
  const m = new Map<string, string>()
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v) }
}

test('옛 청크 오류 → 한 번 새로고침, 10초 안에 또 나면 새로고침하지 않고 오류를 그대로 둔다', () => {
  let t = 1_000_000
  const storage = memory()
  const a = fakeWindow(storage)
  reloadOnStaleChunk(a.win, () => t)
  expect(a.fire()).toBe(true)
  expect(a.reloads()).toBe(1)

  // 새로고침 뒤 새 페이지(같은 sessionStorage)에서 또 실패 → 무한 반복 막기
  t += 3_000
  const b = fakeWindow(storage)
  reloadOnStaleChunk(b.win, () => t)
  expect(b.fire()).toBe(false)
  expect(b.reloads()).toBe(0)

  // 한참 뒤(다음 배포) 같은 탭에서 다시 나면 또 한 번 새로고침
  t += 60_000
  expect(b.fire()).toBe(true)
  expect(b.reloads()).toBe(1)
})

test('sessionStorage를 못 쓰면 새로고침하지 않는다(가드 없이 반복될 수 있어서)', () => {
  const blocked = {
    getItem: () => { throw new DOMException('denied', 'SecurityError') },
    setItem: () => { throw new DOMException('denied', 'SecurityError') },
  }
  const w = fakeWindow(blocked)
  reloadOnStaleChunk(w.win)
  expect(w.fire()).toBe(false)
  expect(w.reloads()).toBe(0)
})
