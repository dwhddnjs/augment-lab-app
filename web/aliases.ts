// vite·vitest가 함께 쓰는 경로 별칭 — 저장소 data/와 Android 글리프맵을 복사 없이 읽는다
import { fileURLToPath } from 'node:url'

const at = (p: string) => fileURLToPath(new URL(p, import.meta.url))

export const aliases = {
  '@data': at('../data'),
  '@glyphmaps': at('../native/android/app/src/main/assets/glyphmaps'),
}
export const repoRoot = at('..')
