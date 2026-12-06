// 데이터 로더 — 시그니처는 W-00이 고정, 모델·인덱스는 W-02a가 채운다.
// 서버(프리렌더)와 클라이언트 모두 렌더 전에 loadGameData(locale)를 await 하고, 렌더 중에는 gameData(locale)로 동기로 읽는다.
import type { Locale } from './locale.ts'

type LocaleBundle = typeof import('./bundle.ko.ts')
type SharedBundle = {
  version: typeof import('@data/version.json')
  tierlist: typeof import('@data/tierlist.json')
  aramItemIds: typeof import('@data/aram-item-ids.json')
}
export type GameData = LocaleBundle & SharedBundle & { locale: Locale }

const loaded = new Map<Locale, GameData>()
const pending = new Map<Locale, Promise<GameData>>()

async function loadShared(): Promise<SharedBundle> {
  const [version, tierlist, aramItemIds] = await Promise.all([
    import('@data/version.json'),
    import('@data/tierlist.json'),
    import('@data/aram-item-ids.json'),
  ])
  return { version: version.default, tierlist: tierlist.default, aramItemIds: aramItemIds.default }
}

/** 로케일 데이터를 한 번만 내려받는다(같은 로케일 동시 호출은 같은 Promise) */
export function loadGameData(locale: Locale): Promise<GameData> {
  const hit = loaded.get(locale)
  if (hit) return Promise.resolve(hit)
  let p = pending.get(locale)
  if (!p) {
    const bundle = locale === 'en' ? import('./bundle.en.ts') : import('./bundle.ko.ts')
    p = Promise.all([bundle, loadShared()]).then(([b, shared]) => {
      const data: GameData = { ...b, ...shared, locale }
      loaded.set(locale, data)
      pending.delete(locale)
      return data
    })
    pending.set(locale, p)
  }
  return p
}

/** 렌더 중 동기 읽기. loadGameData를 먼저 await 하지 않았으면 던진다(라우트·클라이언트 엔트리가 보장) */
export function gameData(locale: Locale): GameData {
  const hit = loaded.get(locale)
  if (!hit) throw new Error(`gameData(${locale}): loadGameData를 먼저 await 해야 한다`)
  return hit
}
