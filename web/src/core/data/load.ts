// 데이터 로더 — 시그니처는 W-00이 고정, 모델·인덱스는 W-02a.
// 서버(프리렌더)와 클라이언트 모두 렌더 전에 loadGameData(locale)를 await 하고, 렌더 중에는 gameData(locale)로 동기로 읽는다.
import { registerAugmentIconUrls } from './cdn.ts'
import type { Locale } from './locale.ts'
import type {
  Augment,
  Champion,
  ChampionSpells,
  HeadlinerTexts,
  Item,
  TierItem,
  TierlistFile,
  VersionInfo,
} from './models.ts'

/** 한 로케일의 데이터와 조회 인덱스 (RN use-augments·use-items·use-champions… 훅을 합친 것) */
export interface GameData {
  locale: Locale
  version: VersionInfo
  /** 전체 증강 — 저장된 빌드 조회용(지금 풀에 없는 증강도 포함) */
  augments: Augment[]
  augmentsById: ReadonlyMap<string, Augment>
  /** 칼바람에서 실제로 뽑히는 증강만(modes에 'aram'). 뽑기·목록은 반드시 이걸 쓴다 */
  augmentPool: Augment[]
  champions: Champion[]
  championsById: ReadonlyMap<string, Champion>
  /** TierRow.key(숫자 문자열) → 챔피언 */
  championsByKey: ReadonlyMap<string, Champion>
  championSpells: Record<string, ChampionSpells>
  /** 전체 아이템 — 조회용 */
  items: Item[]
  itemsById: ReadonlyMap<string, Item>
  /** 칼바람 상점 아이템만(aram-item-ids, items 순서 유지) */
  itemPool: Item[]
  aramItemIds: string[]
  headliners: HeadlinerTexts
  tierlist: TierlistFile
  tierlistItems: TierItem[]
  /** 티어리스트 아이템 사전 — items.json에 없는 id도 있다 */
  tierItemsById: ReadonlyMap<string, TierItem>
}

const byId = <T extends { id: string }>(list: T[]) => new Map(list.map((x) => [x.id, x]))

/** 라이엇이 id를 바꾼 아이템(옛 → 새) — 옛 id로 저장된 빌드도 새 아이템으로 읽는다. iOS·Android GameData와 같은 표 */
// ponytail: 코드에 둔 표라 원격 데이터만으론 못 늘린다. id 변경이 잦아지면 data/ JSON으로
export const ITEM_ID_ALIASES: Readonly<Record<string, string>> = { '3097': '3095' } // 16.24.1 폭풍갈퀴

function withItemAliases<T>(m: Map<string, T>): Map<string, T> {
  for (const [old, now] of Object.entries(ITEM_ID_ALIASES)) {
    const it = m.get(now)
    if (it && !m.has(old)) m.set(old, it)
  }
  return m
}

const loaded = new Map<Locale, GameData>()
const pending = new Map<Locale, Promise<GameData>>()

async function loadShared() {
  const [version, tierlist, aramItemIds] = await Promise.all([
    import('@data/version.json'),
    import('@data/tierlist.json'),
    import('@data/aram-item-ids.json'),
  ])
  return {
    version: version.default as VersionInfo,
    tierlist: tierlist.default as unknown as TierlistFile,
    aramItemIds: aramItemIds.default as string[],
  }
}

/** 로케일 데이터를 한 번만 내려받는다(같은 로케일 동시 호출은 같은 Promise) */
export function loadGameData(locale: Locale): Promise<GameData> {
  const hit = loaded.get(locale)
  if (hit) return Promise.resolve(hit)
  let p = pending.get(locale)
  if (!p) {
    const bundle = locale === 'en' ? import('./bundle.en.ts') : import('./bundle.ko.ts')
    p = Promise.all([bundle, loadShared()]).then(([b, shared]) => {
      const augments = b.augments as unknown as Augment[]
      registerAugmentIconUrls(augments)
      const champions = b.champions as Champion[]
      const items = b.items as unknown as Item[]
      const tierlistItems = b.tierlistItems as TierItem[]
      const pool = new Set(shared.aramItemIds)
      const data: GameData = {
        locale,
        ...shared,
        augments,
        augmentsById: byId(augments),
        augmentPool: augments.filter((a) => a.modes.includes('aram')),
        champions,
        championsById: byId(champions),
        championsByKey: new Map(champions.map((c) => [c.key, c])),
        championSpells: b.championSpells as unknown as Record<string, ChampionSpells>,
        items,
        itemsById: withItemAliases(byId(items)),
        itemPool: items.filter((it) => pool.has(it.id)),
        headliners: b.headliners as unknown as HeadlinerTexts,
        tierlistItems,
        tierItemsById: byId(tierlistItems),
      }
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
