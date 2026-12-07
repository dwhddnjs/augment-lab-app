import { defineConfig, devices } from '@playwright/test'
import { ports } from './aliases.ts'

const url = `http://localhost:${ports.e2e}`

// 정적 결과물(dist/client)을 Cloudflare Pages와 같은 규칙으로 띄워 검사한다. 먼저 `npm run build`.
// 포트는 워크트리마다 다르고 남의 서버를 재사용하지 않는다 — 병렬 세션이 서로의 빌드를 검사하지 않게.
export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  reporter: 'list',
  use: { baseURL: url },
  webServer: { command: `npm run preview -- --port ${ports.e2e}`, url, reuseExistingServer: false, timeout: 60_000 },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'iphone', use: { ...devices['iPhone 15'] } },
    { name: 'pixel', use: { ...devices['Pixel 7'] } },
    { name: 'iphone-landscape', use: { ...devices['iPhone 15 landscape'], viewport: { width: 844, height: 390 } } },
  ],
})
