// 단위 테스트 — DB 없이, 소스 옆 *.test.ts
import swc from 'unplugin-swc'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [swc.vite()],
  test: { include: ['src/**/*.test.ts'] },
})
