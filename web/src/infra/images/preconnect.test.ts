import { expect, test } from 'vitest'
import { augmentImageUrls, championClassIconUrl, championSplashUrl, championSquareUrl, cdragonIconUrl } from '../../core/data/cdn.ts'
import { IMAGE_ORIGINS } from './preconnect.ts'

test('cdn.ts 주소의 호스트가 전부 preconnect 목록에 있다', () => {
  const urls = [
    championSquareUrl('Ahri.png'),
    championSplashUrl('Ahri'),
    cdragonIconUrl('/lol-game-data/assets/x.png'),
    ...augmentImageUrls('/lol-game-data/assets/ASSETS/UX/Cherry/Augments/Icons/Foo_small.png'),
    championClassIconUrl('Mage')!,
  ]
  for (const u of urls) expect(IMAGE_ORIGINS).toContain(new URL(u).origin)
})
