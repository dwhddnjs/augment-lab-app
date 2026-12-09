// 이메일 코드 발송·검증 (spec/auth.md §2)
import { Inject, Injectable, Logger } from '@nestjs/common'
import { AccountService } from '../account/account.service'
import { normalizeEmail } from '../account/normalize'
import { ApiError } from '../common/api-error'
import { Clock } from '../common/clock'
import { Config } from '../config'
import { PrismaService } from '../db/prisma.service'
import { type ApiPlatform, type Session, SessionService } from '../session/session.service'
import { CODE_TTL_MS, codeHmac, DAILY_MAIL_LIMIT, emailTag, kstDay, Limiter, type Locale, MAX_ATTEMPTS, mailText, newCode, sameHmac } from './code'
import { Mailer } from './mailer'

const MIN = 60_000
const HOUR = 60 * MIN

/** 429 + Retry-After(초) */
export class RateLimited extends ApiError {
  constructor(readonly retryAfter: number) {
    super(429, 'rate_limited')
  }
}

@Injectable()
export class EmailService {
  private readonly log = new Logger('Email')
  private readonly perEmail = new Limiter([
    [MIN, 1],
    [HOUR, 5],
  ])
  private readonly perIp = new Limiter([[HOUR, 20]])
  // ponytail: 하루 카운터도 프로세스 메모리(서버 1대) — 재시작하면 0. 여러 대면 DB로
  private daily = { day: '', count: 0 }

  constructor(
    private readonly db: PrismaService,
    private readonly clock: Clock,
    private readonly cfg: Config,
    private readonly accounts: AccountService,
    private readonly sessions: SessionService,
    @Inject(Mailer) private readonly mailer: Mailer | null,
  ) {}

  /** 이메일이 처음이든 아니든 같은 결과(가입 = 로그인) — 존재 여부를 드러내지 않는다 */
  async start(rawEmail: string, locale: Locale, ip: string): Promise<void> {
    if (!this.mailer) throw new ApiError(503, 'not_configured')
    const email = normalizeEmail(rawEmail)
    const now = this.clock.now()
    const day = kstDay(now)
    if (this.daily.day !== day) this.daily = { day, count: 0 }
    if (this.daily.count >= DAILY_MAIL_LIMIT) throw new ApiError(503, 'daily_mail_limit')
    // IP 제한은 전역 속도 제한과 같은 스위치(RATE_LIMIT). 이메일별 제한은 늘 켠다(메일 폭탄 방지)
    const ipWait = this.cfg.rateLimit ? this.perIp.take(ip, now.getTime()) : 0
    if (ipWait) throw new RateLimited(ipWait)
    const wait = this.perEmail.take(email, now.getTime())
    if (wait) throw new RateLimited(wait)
    this.daily.count++

    const code = newCode()
    await this.db.$transaction([
      // 이 이메일의 이전 코드 + 누구 것이든 만료된 코드(가입 안 한 사람의 이메일을 남기지 않는다 — 개인정보처리방침 10분)
      this.db.emailCode.deleteMany({ where: { OR: [{ email }, { expiresAt: { lt: now } }] } }),
      this.db.emailCode.create({
        data: { email, codeHmac: codeHmac(this.cfg.codePepper, email, code), expiresAt: new Date(now.getTime() + CODE_TTL_MS) },
      }),
    ])
    try {
      await this.mailer.send({ to: email, ...mailText(locale, code) })
    } catch (err) {
      // nodemailer 오류 문구엔 주소가 들어갈 수 있다 → 코드만 남긴다
      this.log.error(`발송 실패 ${emailTag(email)} ${(err as { code?: string }).code ?? 'unknown'}`)
      throw new ApiError(500, 'internal')
    }
  }

  async verify(rawEmail: string, code: string, platform: ApiPlatform): Promise<Session> {
    const email = normalizeEmail(rawEmail)
    const now = this.clock.now()
    const row = await this.db.emailCode.findFirst({ where: { email }, orderBy: { createdAt: 'desc' } })
    if (!row || row.expiresAt <= now) {
      if (row) await this.db.emailCode.deleteMany({ where: { id: row.id } })
      throw new ApiError(400, 'invalid_code')
    }
    if (!sameHmac(row.codeHmac, codeHmac(this.cfg.codePepper, email, code))) {
      // 동시 요청이 먼저 지웠으면 update가 실패한다 → 그냥 틀림
      const bumped = await this.db.emailCode.update({ where: { id: row.id }, data: { attempts: { increment: 1 } } }).catch(() => null)
      if (bumped && bumped.attempts >= MAX_ATTEMPTS) await this.db.emailCode.deleteMany({ where: { id: row.id } })
      throw new ApiError(400, 'invalid_code')
    }
    // 동시에 두 번 맞혀도 한 번만 통과(지운 쪽만)
    const { count } = await this.db.emailCode.deleteMany({ where: { id: row.id } })
    if (count === 0) throw new ApiError(400, 'invalid_code')
    const userId = await this.accounts.findOrCreateUser({ provider: 'EMAIL', subject: email, email, emailVerified: true })
    return this.sessions.issueSession(userId, platform)
  }
}
