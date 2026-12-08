// 환경 변수 검증 — 필수값이 없으면 부팅 실패. 메일·구글·애플은 선택(없으면 그 기능만 503 not_configured)
import { z } from 'zod'

const opt = z.string().min(1).optional()

const Env = z.object({
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  PORT: z.coerce.number().int().positive().default(3000),
  DATABASE_URL: z.string().url(),
  SESSION_PEPPER: z.string().min(16),
  CODE_PEPPER: z.string().min(16),
  PUBLIC_WEB_ORIGIN: z.string().url(), // https://augmentlab.pages.dev — CORS·구글 로그인 뒤 웹으로 돌아갈 곳
  API_PUBLIC_URL: z.string().url(), // https://<이름>.duckdns.org — 구글 콜백 주소를 만든다
  RATE_LIMIT: z.enum(['on', 'off']).default('on'), // 테스트에서만 off
  SMTP_HOST: opt,
  SMTP_PORT: z.coerce.number().int().positive().default(587),
  SMTP_USER: opt,
  SMTP_PASS: opt,
  MAIL_FROM: opt,
  GOOGLE_CLIENT_ID: opt,
  GOOGLE_CLIENT_SECRET: opt,
  APPLE_CLIENT_ID: z.string().default('com.augmentlab'),
  APPLE_TEAM_ID: opt,
  APPLE_KEY_ID: opt,
  APPLE_PRIVATE_KEY: opt, // .p8 내용(PEM). 줄바꿈은 \n 으로 적어도 된다
  APPLE_TOKEN_KEY: opt, // 애플 refresh token 암호화 키(AES-256-GCM, base64 32바이트)
})

export class Config {
  readonly nodeEnv
  readonly port
  readonly databaseUrl
  readonly sessionPepper
  readonly codePepper
  readonly webOrigin
  readonly apiUrl
  readonly rateLimit
  readonly mail
  readonly google
  readonly apple

  constructor(env: Record<string, string | undefined>) {
    const e = Env.parse(env)
    this.nodeEnv = e.NODE_ENV
    this.port = e.PORT
    this.databaseUrl = e.DATABASE_URL
    this.sessionPepper = e.SESSION_PEPPER
    this.codePepper = e.CODE_PEPPER
    this.webOrigin = new URL(e.PUBLIC_WEB_ORIGIN).origin
    this.apiUrl = e.API_PUBLIC_URL.replace(/\/$/, '')
    this.rateLimit = e.RATE_LIMIT === 'on'
    this.mail =
      e.SMTP_HOST && e.SMTP_USER && e.SMTP_PASS
        ? { host: e.SMTP_HOST, port: e.SMTP_PORT, user: e.SMTP_USER, pass: e.SMTP_PASS, from: e.MAIL_FROM ?? e.SMTP_USER }
        : null
    this.google =
      e.GOOGLE_CLIENT_ID && e.GOOGLE_CLIENT_SECRET ? { clientId: e.GOOGLE_CLIENT_ID, clientSecret: e.GOOGLE_CLIENT_SECRET } : null
    this.apple =
      e.APPLE_TEAM_ID && e.APPLE_KEY_ID && e.APPLE_PRIVATE_KEY && e.APPLE_TOKEN_KEY
        ? {
            clientId: e.APPLE_CLIENT_ID,
            teamId: e.APPLE_TEAM_ID,
            keyId: e.APPLE_KEY_ID,
            privateKey: e.APPLE_PRIVATE_KEY.replace(/\\n/g, '\n'),
            tokenKey: e.APPLE_TOKEN_KEY,
          }
        : null
  }

  get isProduction() {
    return this.nodeEnv === 'production'
  }
}
