import mciMap from '@glyphmaps/MaterialCommunityIcons.json'
import miMap from '@glyphmaps/MaterialIcons.json'
import { expect, test } from 'vitest'
import { iconCodepoints } from './Icon.tsx'

// 표의 코드포인트가 Android가 쓰는 글리프맵과 같아야 한다(앱과 같은 모양)
test('MCI·MI 코드포인트 = Android 글리프맵', () => {
  const mci = mciMap as Record<string, number>
  const mi = miMap as Record<string, number>
  for (const [name, cp] of Object.entries(iconCodepoints.mci)) expect([name, cp]).toEqual([name, mci[name]])
  for (const [name, cp] of Object.entries(iconCodepoints.mi)) expect([name, cp]).toEqual([name, mi[name]])
})
