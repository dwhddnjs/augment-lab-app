// 배포 뒤 옛 청크(JS·CSS)가 사라지면 Vite가 'vite:preloadError'를 낸다(WebKit은 "Unable to preload CSS").
// 열려 있던 탭이 새 HTML을 받도록 한 번만 새로고침한다. 방금 새로고침했는데 또 나면 진짜 오류 → 기본 처리(throw)에 맡긴다.
const KEY = 'alab:stale-chunk-reload'
const GUARD_MS = 10_000

export type StaleChunkWindow = {
  addEventListener(type: string, listener: (e: Event) => void): void
  readonly sessionStorage: Pick<Storage, 'getItem' | 'setItem'>
  readonly location: { reload(): void }
}

export function reloadOnStaleChunk(win: StaleChunkWindow, now: () => number = Date.now): void {
  win.addEventListener('vite:preloadError', (e) => {
    try {
      // sessionStorage를 못 쓰면(차단된 저장소) 가드도 못 두므로 새로고침하지 않는다 — catch로 빠진다
      const last = Number(win.sessionStorage.getItem(KEY)) || 0
      if (now() - last < GUARD_MS) return
      win.sessionStorage.setItem(KEY, String(now()))
    } catch {
      return
    }
    e.preventDefault()
    win.location.reload()
  })
}
