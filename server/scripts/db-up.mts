// npm run db:up — 공용 Postgres(Docker)를 띄우고, 이 워크트리 DB를 만들어 마이그레이션하고, server/.env가 없으면 만든다
import { execFileSync, spawnSync } from 'node:child_process'
import { randomBytes } from 'node:crypto'
import { existsSync, writeFileSync } from 'node:fs'
import { dbNames, dbUrl, ports } from '../aliases.mts'
import { ensureDatabase, migrate } from './db.mts'

if (!process.env.PG_ADMIN_URL) {
  if (spawnSync('docker', ['version'], { stdio: 'ignore' }).status !== 0) {
    console.error('Docker가 없습니다. Docker Desktop(또는 OrbStack)을 켜거나, 쓸 Postgres 관리 주소를 PG_ADMIN_URL로 주세요.')
    process.exit(1)
  }
  execFileSync('docker', ['compose', '-f', 'compose.dev.yml', 'up', '-d', '--wait'], { stdio: 'inherit' })
}

await ensureDatabase(dbNames.dev)
migrate(dbNames.dev)

if (!existsSync('.env')) {
  const secret = () => randomBytes(24).toString('base64url')
  writeFileSync(
    '.env',
    `# 이 워크트리 개발용 — npm run db:up이 만들었다. 비밀값은 여기에만, 커밋 금지(git 무시)
NODE_ENV=development
PORT=${ports.dev}
DATABASE_URL=${dbUrl(dbNames.dev)}
SESSION_PEPPER=${secret()}
CODE_PEPPER=${secret()}
PUBLIC_WEB_ORIGIN=http://localhost:${ports.web}
API_PUBLIC_URL=http://localhost:${ports.dev}
# 메일(S-03): SMTP_HOST=smtp.gmail.com SMTP_USER= SMTP_PASS= (앱 비밀번호)
# 구글(S-04): GOOGLE_CLIENT_ID= GOOGLE_CLIENT_SECRET=
# 애플(S-05): APPLE_TEAM_ID= APPLE_KEY_ID= APPLE_PRIVATE_KEY= APPLE_TOKEN_KEY=
`,
  )
  console.log('server/.env 만듦')
}
console.log(`DB ${dbNames.dev} 준비됨 · 개발 서버 http://localhost:${ports.dev} (npm run start:dev)`)
