// 통합 테스트 — 진짜 Postgres(워크트리 전용 aal_<slot>_test). 파일끼리 DB를 같이 쓰므로 순서대로
import swc from 'unplugin-swc'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [swc.vite()],
  test: {
    include: ['test/**/*.test.ts'],
    globalSetup: ['test/global-setup.ts'],
    fileParallelism: false,
    hookTimeout: 60_000,
  },
})
