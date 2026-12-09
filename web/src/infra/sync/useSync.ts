// 빌드 동기화 연결(spec sync.md §4) — 로그인 중에만: 로그인·마운트 직후, 빌드가 바뀌면 2초 뒤, 탭이 보이면(30초 규칙), 숨으면 keepalive
import { useEffect } from 'react'
import { accountStore, api, useAccount } from '../account/account-store.ts'
import { kv } from '../kv.ts'
import { buildStore } from '../storage/build-store.ts'
import { createSyncEngine } from './engine.ts'

const engine = createSyncEngine({
  kv,
  builds: buildStore,
  api,
  userId: () => {
    const s = accountStore.getSnapshot()
    return s.status === 'signedIn' ? s.user.id : null
  },
})

/** 앱 셸이 한 번 부른다(AppShell) */
export function useSync(): void {
  const account = useAccount()
  const userId = account.status === 'signedIn' ? account.user.id : null
  useEffect(() => {
    if (!userId) return
    void engine.run({ force: true })
    const off = buildStore.subscribe(engine.onBuildsChanged)
    const onVisibility = () => (document.visibilityState === 'visible' ? engine.onVisible() : engine.onHidden())
    document.addEventListener('visibilitychange', onVisibility)
    return () => {
      off()
      document.removeEventListener('visibilitychange', onVisibility)
      engine.stop()
    }
  }, [userId])
}

/** 지금 한 번 동기화하고 끝날 때까지 기다린다(로그아웃 직전 등) */
export const flushSync = (): Promise<void> => engine.flush()
