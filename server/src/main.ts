import { existsSync } from 'node:fs'
import { Logger } from '@nestjs/common'
import { NestFactory } from '@nestjs/core'
import type { NestExpressApplication } from '@nestjs/platform-express'
import { AppModule } from './app.module'
import { setupApp } from './common/setup'
import { Config } from './config'

async function bootstrap() {
  if (existsSync('.env')) process.loadEnvFile('.env') // 개발: npm run db:up이 만든 server/.env. 운영은 compose가 넘긴다
  const cfg = new Config(process.env)
  const app = await NestFactory.create<NestExpressApplication>(AppModule.register(cfg), { bodyParser: false })
  setupApp(app, cfg)
  app.enableShutdownHooks()
  await app.listen(cfg.port)
  Logger.log(`http://localhost:${cfg.port}`, 'Server')
}

void bootstrap()
