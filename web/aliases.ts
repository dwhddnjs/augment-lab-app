// vite·vitest가 함께 쓰는 경로 별칭 — 저장소 data/와 Android 글리프맵을 복사 없이 읽는다
import { fileURLToPath } from 'node:url'

const at = (p: string) => fileURLToPath(new URL(p, import.meta.url))

export const aliases = {
  '@data': at('../data'),
  '@glyphmaps': at('../native/android/app/src/main/assets/glyphmaps'),
}
export const repoRoot = at('..')

// 워크트리마다 다른 포트 — 병렬 세션이 남의 dev·preview 서버에 붙지 않게(같은 폴더면 늘 같은 포트)
const slot = [...repoRoot].reduce((h, c) => (h * 31 + c.charCodeAt(0)) % 97, 0)
export const ports = { dev: 5173 + slot, e2e: 8788 + slot }
