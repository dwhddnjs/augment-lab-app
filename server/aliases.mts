// 워크트리마다 다른 포트·DB — 병렬 세션이 남의 서버·DB에 붙지 않게(web/aliases.ts와 같은 slot)
import { fileURLToPath } from 'node:url'

export const repoRoot = fileURLToPath(new URL('..', import.meta.url))
export const slot = [...repoRoot].reduce((h, c) => (h * 31 + c.charCodeAt(0)) % 97, 0)
export const ports = { dev: 4000 + slot, web: 5173 + slot }
export const dbNames = { dev: `aal_${slot}`, test: `aal_${slot}_test` }

// 공용 Postgres(compose.dev.yml, 프로젝트 aal-dev)의 관리 접속. 다른 Postgres를 쓰려면 PG_ADMIN_URL
export const pgAdminUrl = process.env.PG_ADMIN_URL ?? 'postgresql://postgres:postgres@localhost:5433/postgres'
export const dbUrl = (name: string) => {
  const u = new URL(pgAdminUrl)
  u.pathname = `/${name}`
  return u.toString()
}
