import { defineConfig, devices } from '@playwright/test'

// 정적 결과물(dist/client)을 Cloudflare Pages와 같은 규칙으로 띄워 검사한다. 먼저 `npm run build`.
export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  reporter: 'list',
  use: { baseURL: 'http://localhost:8788' },
  webServer: { command: 'npm run preview', url: 'http://localhost:8788', reuseExistingServer: true, timeout: 60_000 },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'iphone', use: { ...devices['iPhone 15'] } },
    { name: 'pixel', use: { ...devices['Pixel 7'] } },
    { name: 'iphone-landscape', use: { ...devices['iPhone 15 landscape'] } },
  ],
})
