// Nest 앱에 HTTP 공통 규칙을 건다 — main.ts와 테스트(createTestApp)가 같은 함수를 쓴다 (spec/api.md §0)
import type { NestExpressApplication } from '@nestjs/platform-express'
import type { NextFunction, Request, Response } from 'express'
import type { Config } from '../config'
import { isAllowedOrigin } from './cors'
import { ErrorFilter, sendError } from './error.filter'

export function setupApp(app: NestExpressApplication, cfg: Config) {
  app.set('trust proxy', 1) // Caddy 한 단 뒤 — 속도 제한이 진짜 IP를 본다
  app.enableCors({
    origin: (origin, cb) => cb(null, !origin || isAllowedOrigin(origin, cfg.webOrigin, !cfg.isProduction)),
    allowedHeaders: ['Authorization', 'Content-Type'],
    methods: ['GET', 'POST', 'DELETE'],
    maxAge: 600,
  })
  app.useBodyParser('json', { limit: '1mb' })
  // 본문 파서 오류(1MB 초과·깨진 JSON)는 Nest 필터에 닿지 않는다 → 여기서 같은 형식으로
  app.use((err: unknown, req: Request, res: Response, _next: NextFunction) => sendError(err, req, res))
  app.useGlobalFilters(new ErrorFilter())
  app.disable('x-powered-by')
}
