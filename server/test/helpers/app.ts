// 통합 테스트용 앱 — 진짜 Postgres 테스트 DB + main.ts와 같은 HTTP 규칙(setupApp)
import type { Type } from '@nestjs/common'
import type { NestExpressApplication } from '@nestjs/platform-express'
import { Test } from '@nestjs/testing'
import request from 'supertest'
import { dbNames, dbUrl } from '../../aliases.mts'
import { AppModule } from '../../src/app.module'
import { Clock } from '../../src/common/clock'
import { setupApp } from '../../src/common/setup'
import { Config } from '../../src/config'
import { PrismaService } from '../../src/db/prisma.service'
import { type ApiPlatform, SessionService } from '../../src/session/session.service'
import { FakeClock } from './clock'

/** 테스트 기본 환경 — 비밀값은 가짜, 속도 제한은 꺼 둔다(켜려면 env: {RATE_LIMIT: 'on'}) */
export const testEnv = {
  NODE_ENV: 'test',
  DATABASE_URL: dbUrl(dbNames.test),
  SESSION_PEPPER: 'test-session-pepper-not-secret',
  CODE_PEPPER: 'test-code-pepper-not-secret',
  PUBLIC_WEB_ORIGIN: 'https://augmentlab.pages.dev',
  API_PUBLIC_URL: 'http://localhost:4000',
  RATE_LIMIT: 'off',
}

/** controllers: 이 테스트에서만 붙이는 컨트롤러(예: 가드만 시험하는 경로) */
export async function createTestApp(opts: { env?: Record<string, string>; clock?: FakeClock; controllers?: Type[] } = {}) {
  const cfg = new Config({ ...testEnv, ...opts.env })
  const clock = opts.clock ?? new FakeClock()
  const moduleRef = await Test.createTestingModule({ imports: [AppModule.register(cfg)], controllers: opts.controllers })
    .overrideProvider(Clock)
    .useValue(clock)
    .compile()
  const app = moduleRef.createNestApplication<NestExpressApplication>({ bodyParser: false, logger: ['error'] })
  setupApp(app, cfg)
  await app.init()
  const db = app.get(PrismaService)
  return {
    app,
    clock,
    db,
    http: () => request(app.getHttpServer()),
    close: () => app.close(),
  }
}

export type TestApp = Awaited<ReturnType<typeof createTestApp>>

/** 모든 표 비우기(users를 지우면 딸린 표는 cascade) */
export async function resetDb(t: TestApp) {
  await t.db.$executeRawUnsafe('TRUNCATE users, email_codes, auth_flows CASCADE')
}

/** 로그인 흐름 없이 사용자 + 세션을 바로 만든다 → Bearer 토큰 */
export async function signIn(t: TestApp, email = 'a@example.com', platform: ApiPlatform = 'web') {
  const user = await t.db.user.upsert({ where: { email }, create: { email }, update: {} })
  const s = await t.app.get(SessionService).issueSession(user.id, platform)
  return { token: s.token, userId: user.id, session: s }
}
