// 빌드 전에 Android 에셋을 public/으로 복사한다(결과는 gitignore). Android가 정답지라 복사본을 커밋하지 않는다.
//   res/drawable-nodpi/*.png → public/img/   (예: augment_card_frame_gold.png, headliners_bees.png)
//   res/font/*.ttf           → public/fonts/ (MCI·MI 아이콘 폰트)
// 글리프맵(JSON)은 복사하지 않고 별칭 @glyphmaps 로 바로 import 한다.
import { copyFileSync, mkdirSync, readdirSync } from 'node:fs'

const res = new URL('../../native/android/app/src/main/res/', import.meta.url)
const pub = new URL('../public/', import.meta.url)

function copyDir(from: string, to: string, keep: (name: string) => boolean): number {
  const src = new URL(from, res)
  const dst = new URL(to, pub)
  mkdirSync(dst, { recursive: true })
  const names = readdirSync(src).filter(keep)
  for (const n of names) copyFileSync(new URL(n, src), new URL(n, dst))
  return names.length
}

const img = copyDir('drawable-nodpi/', 'img/', (n) => n.endsWith('.png') && !n.startsWith('ic_launcher'))
const fonts = copyDir('font/', 'fonts/', (n) => n.endsWith('.ttf'))
console.log(`copy-assets: img ${img}, fonts ${fonts}`)
