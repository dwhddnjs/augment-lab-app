// 기대값은 iOS CDNTests(RN ddragon.ts를 node로 실행해 뽑은 값)와 같다. 버전만 version.json에서 읽는다.
import { readdirSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import versionData from '@data/version.json'
import {
  augmentImageUrls,
  cdragonIconUrl,
  championCenteredUrl,
  championClassIconUrl,
  championSplashUrl,
  championSquareUrl,
  itemImageUrl,
  localAugmentIcon,
  registerAugmentIconUrls,
  spellImageUrl,
} from './cdn.ts'

const v = versionData.ddragonVersion

describe('증강 아이콘', () => {
  it('폴백 체인 large → base → small', () => {
    expect(augmentImageUrls('/lol-game-data/assets/ASSETS/UX/Cherry/Augments/Icons/ADAPt_small.png')).toEqual([
      'https://raw.communitydragon.org/latest/game/assets/ux/cherry/augments/icons/adapt_large.png',
      'https://raw.communitydragon.org/latest/game/assets/ux/cherry/augments/icons/adapt.png',
      'https://raw.communitydragon.org/latest/plugins/rcp-be-lol-game-data/global/default/assets/ux/cherry/augments/icons/adapt_small.png',
    ])
  })
  it('로컬 아이콘은 네트워크를 건너뛴다', () => {
    const path = '/lol-game-data/assets/ASSETS/UX/Kiwi/Augments/Icons/Bees_small.png'
    expect(localAugmentIcon(path)).toBe('/img/augments_bees.png')
    expect(augmentImageUrls(path)).toEqual([])
    expect(localAugmentIcon('/x/ADAPt_small.png')).toBeUndefined()
    expect(localAugmentIcon('/x/Bees.png')).toBeUndefined()
  })
  it('iconUrl이 있으면 체인 맨 앞, 없는 증강은 그대로', () => {
    const path = '/lol-game-data/assets/ASSETS/UX/Cherry/Augments/Icons/NewOne_small.png'
    const before = augmentImageUrls(path)
    registerAugmentIconUrls([{ iconPath: path, iconUrl: 'https://augmentlab.pages.dev/data/v1/img/newone.png' }])
    expect(augmentImageUrls(path)).toEqual(['https://augmentlab.pages.dev/data/v1/img/newone.png', ...before])
    expect(augmentImageUrls('/x/ADAPt_small.png')).toHaveLength(3)
  })
  it('로컬 아이콘 표 = Android 에셋 augments_*.png', () => {
    const dir = new URL('../../../../native/android/app/src/main/res/drawable-nodpi/', import.meta.url)
    const names = readdirSync(dir)
      .filter((n) => /^augments_\w+\.png$/.test(n))
      .map((n) => n.slice('augments_'.length, -'.png'.length))
    expect(names.length).toBe(10)
    for (const n of names) expect(localAugmentIcon(`/a/${n}_small.png`)).toBe(`/img/augments_${n}.png`)
  })
})

describe('DDragon·CDragon 주소', () => {
  it('버전 있는 것·없는 것', () => {
    expect(championSquareUrl('Aatrox.png')).toBe(`https://ddragon.leagueoflegends.com/cdn/${v}/img/champion/Aatrox.png`)
    expect(itemImageUrl('1001.png')).toBe(`https://ddragon.leagueoflegends.com/cdn/${v}/img/item/1001.png`)
    expect(spellImageUrl('AatroxQ.png')).toBe(`https://ddragon.leagueoflegends.com/cdn/${v}/img/spell/AatroxQ.png`)
    expect(championSplashUrl('Aatrox')).toBe('https://ddragon.leagueoflegends.com/cdn/img/champion/splash/Aatrox_0.jpg')
    expect(championCenteredUrl('Aatrox')).toBe('https://ddragon.leagueoflegends.com/cdn/img/champion/centered/Aatrox_0.jpg')
    expect(cdragonIconUrl('/lol-game-data/assets/DATA/Spells/Icons2D/Summoner_flash.png')).toBe(
      'https://raw.communitydragon.org/latest/plugins/rcp-be-lol-game-data/global/default/data/spells/icons2d/summoner_flash.png',
    )
  })
  it('역할 아이콘', () => {
    expect(championClassIconUrl('Fighter')).toBe(
      'https://raw.communitydragon.org/latest/plugins/rcp-fe-lol-static-assets/global/default/npe-ft-role-icon-fighter.png',
    )
    expect(championClassIconUrl('Unknown')).toBeNull()
  })
})
