import { defineConfig, devices } from '@playwright/test'
import { API, apiPort, WEB, webPort } from './e2e/account/env.ts'

// 계정·동기화 e2e(S-11) — 실제 서버 + 실제 웹 빌드. 일반 e2e(playwright.config.ts)와 따로 돈다(파일 이름 *.e2e.ts).
// - 로컬: 서버를 이 워크트리에서 띄운다(먼저 `npm --prefix server ci && npm --prefix server run db:up` — 그 DB를 쓴다)
// - CI: `deploy/compose.e2e.yml`이 띄운 서버(E2E_API_URL)를 쓴다
// 웹은 API 주소를 넣어 다시 빌드한다 → dist/client가 바뀐다. 끝나고 일반 e2e를 돌리려면 `npm run build`를 다시.
export default defineConfig({
  testDir: 'e2e/account',
  testMatch: '**/*.e2e.ts',
  workers: 1,
  reporter: 'list',
  timeout: 60_000,
  use: { baseURL: WEB, trace: 'retain-on-failure' },
  webServer: [
    ...(process.env.E2E_API_URL
      ? []
      : [
          {
            command: 'npm run build && node dist/main.js',
            cwd: '../server',
            url: `${API}/healthz`,
            env: { NODE_ENV: 'test', RATE_LIMIT: 'off', PORT: String(apiPort), PUBLIC_WEB_ORIGIN: WEB },
            reuseExistingServer: false,
            timeout: 120_000,
          },
        ]),
    {
      command: `npm run build && npm run preview -- --port ${webPort}`,
      url: WEB,
      env: { VITE_API_URL: API },
      reuseExistingServer: false,
      timeout: 300_000,
    },
  ],
  projects: [{ name: 'desktop', use: { ...devices['Desktop Chrome'] } }],
})
