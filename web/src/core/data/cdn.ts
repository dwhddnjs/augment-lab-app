// DDragon·CDragon 이미지 주소 (spec data.md §3, RN src/lib/ddragon.ts)
import versionData from '@data/version.json'

const BASE = 'https://ddragon.leagueoflegends.com'
const CDN = `${BASE}/cdn/${versionData.ddragonVersion}`
const CDRAGON = 'https://raw.communitydragon.org/latest'

export const championSquareUrl = (imageKey: string) => `${CDN}/img/champion/${imageKey}`
export const itemImageUrl = (imageKey: string) => `${CDN}/img/item/${imageKey}`
export const spellImageUrl = (imageKey: string) => `${CDN}/img/spell/${imageKey}`
/** 와이드 splash(1215×717) — 가로 배너 */
export const championSplashUrl = (champId: string) => `${BASE}/cdn/img/champion/splash/${champId}_0.jpg`
/** 챔피언을 가운데 둔 splash(1280×720) — 세로 카드 cover */
export const championCenteredUrl = (champId: string) => `${BASE}/cdn/img/champion/centered/${champId}_0.jpg`

const stripAssetPrefix = (iconPath: string) => iconPath.replace(/^\/lol-game-data\/assets/i, '').toLowerCase()

/** "/lol-game-data/assets/…" → CDragon rcp-be-lol-game-data 경로(전체 소문자) */
export const cdragonIconUrl = (iconPath: string) =>
  `${CDRAGON}/plugins/rcp-be-lol-game-data/global/default${stripAssetPrefix(iconPath)}`

/**
 * CDragon에 컬러 원본이 없는 증강 10개 — Android 에셋(res/drawable-nodpi/augments_*.png)을
 * copy-assets가 public/img/로 복사한 것을 쓴다. CDragon이 large를 내면 여기서 지운다.
 */
const LOCAL_AUGMENT_ICONS = new Set([
  'armoredimpact',
  'bees',
  'bigshot',
  'bluenote',
  'enchantedbuttery',
  'heavyisthecrown',
  'stillhere',
  'takeemdowndowndown',
  'theboomandthebass',
  'totentanz',
])

/** 앱에 넣어 둔 증강 아이콘 주소(/img/augments_<이름>.png). 없으면 undefined */
export function localAugmentIcon(iconPath: string): string | undefined {
  const name = iconPath
    .replace(/.*\//, '')
    .toLowerCase()
    .replace(/_small\.png$/, '')
  return LOCAL_AUGMENT_ICONS.has(name) ? `/img/augments_${name}.png` : undefined
}

/** iconPath → iconUrl(증강 JSON의 선택 필드). loadGameData가 채운다 — 비어 있으면 체인은 예전 그대로 */
const iconUrls = new Map<string, string>()
export function registerAugmentIconUrls(augments: ReadonlyArray<{ iconPath: string; iconUrl?: string }>) {
  for (const a of augments) if (a.iconUrl) iconUrls.set(a.iconPath, a.iconUrl)
}

/**
 * 증강 아이콘 폴백 체인 [iconUrl?, large, base, small] — 첫 성공 주소를 쓴다.
 * large: CDragon game/ 아래 `_small` → `_large`, base: `_small` 제거, small: cdragonIconUrl.
 * 로컬 아이콘이면 받을 게 없어 []다.
 */
export function augmentImageUrls(iconPath: string): string[] {
  if (localAugmentIcon(iconPath)) return []
  const game = `${CDRAGON}/game${stripAssetPrefix(iconPath)}`
  const published = iconUrls.get(iconPath)
  return [...(published ? [published] : []), game.replace(/_small(\.\w+)$/i, '_large$1'), game.replace(/_small(\.\w+)$/i, '$1'), cdragonIconUrl(iconPath)]
}

const CLASS_ICON_TAGS = new Set(['Fighter', 'Mage', 'Assassin', 'Tank', 'Marksman', 'Support'])

/** 역할 아이콘. 6개 역할 밖이면 null */
export const championClassIconUrl = (tag: string): string | null =>
  CLASS_ICON_TAGS.has(tag)
    ? `${CDRAGON}/plugins/rcp-fe-lol-static-assets/global/default/npe-ft-role-icon-${tag.toLowerCase()}.png`
    : null
