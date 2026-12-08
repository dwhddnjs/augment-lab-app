// 어디서나 주입되는 바닥: 설정·시계·DB·세션
import { type DynamicModule, Global, Module } from '@nestjs/common'
import { Config } from '../config'
import { PrismaService } from '../db/prisma.service'
import { SessionService } from '../session/session.service'
import { Clock } from './clock'

@Global()
@Module({})
export class CoreModule {
  static register(cfg: Config): DynamicModule {
    const providers = [{ provide: Config, useValue: cfg }, Clock, PrismaService, SessionService]
    return { module: CoreModule, providers, exports: providers }
  }
}
