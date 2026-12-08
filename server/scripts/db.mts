// 워크트리 DB 만들기·마이그레이션 — db:up과 통합 테스트(global-setup)가 같이 쓴다
import { execFileSync } from 'node:child_process'
import pg from 'pg'
import { dbUrl, pgAdminUrl } from '../aliases.mts'

export async function ensureDatabase(name: string) {
  const c = new pg.Client(pgAdminUrl)
  await c.connect()
  try {
    const { rowCount } = await c.query('SELECT 1 FROM pg_database WHERE datname = $1', [name])
    if (!rowCount) await c.query(`CREATE DATABASE "${name}"`)
  } finally {
    await c.end()
  }
}

export function migrate(name: string) {
  execFileSync('npx', ['prisma', 'migrate', 'deploy'], {
    stdio: ['ignore', 'ignore', 'inherit'],
    env: { ...process.env, DATABASE_URL: dbUrl(name) },
  })
}
