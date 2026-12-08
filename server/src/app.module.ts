import { type DynamicModule, Module } from '@nestjs/common'
import { APP_GUARD } from '@nestjs/core'
import { ThrottlerGuard, ThrottlerModule } from '@nestjs/throttler'
import type { Request } from 'express'
import { AccountModule } from './account/account.module'
import { CoreModule } from './common/core.module'
import type { Config } from './config'
import { EmailModule } from './email/email.module'
import { HealthController } from './health/health.controller'
import { AppleModule } from './oauth/apple/apple.module'
import { GoogleModule } from './oauth/google/google.module'
import { SyncModule } from './sync/sync.module'
import { TestingModule } from './testing/testing.module'

const MINUTE = 60_000

@Module({})
export class AppModule {
  static register(cfg: Config): DynamicModule {
    const off = !cfg.rateLimit
    return {
      module: AppModule,
      imports: [
        CoreModule.register(cfg),
        // IP 기준(trust proxy) 전역 60/분 + /v1/auth/* 20/분. 이메일별 제한은 S-03
        ThrottlerModule.forRoot([
          { name: 'default', ttl: MINUTE, limit: 60, skipIf: () => off },
          {
            name: 'auth',
            ttl: MINUTE,
            limit: 20,
            skipIf: (ctx) => off || !ctx.switchToHttp().getRequest<Request>().path.startsWith('/v1/auth/'),
          },
        ]),
        AccountModule,
        EmailModule,
        GoogleModule,
        AppleModule,
        SyncModule,
        ...(cfg.nodeEnv === 'test' ? [TestingModule] : []),
      ],
      controllers: [HealthController],
      providers: [{ provide: APP_GUARD, useClass: ThrottlerGuard }],
    }
  }
}
