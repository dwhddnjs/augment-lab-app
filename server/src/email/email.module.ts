// POST /v1/auth/email/start·verify (spec/api.md §1 이메일 코드)
import { Body, Controller, HttpCode, Module, Post, Req, Res } from '@nestjs/common'
import type { Request, Response } from 'express'
import { z } from 'zod'
import { AccountModule } from '../account/account.module'
import { ZodPipe } from '../common/zod.pipe'
import { Config } from '../config'
import { EmailService, RateLimited } from './email.service'
import { Mailer, MemoryMailer, SmtpMailer } from './mailer'

const Email = z.string().trim().max(254).pipe(z.email())
const StartBody = z.object({ email: Email, locale: z.enum(['ko', 'en']).catch('en') })
const VerifyBody = z.object({ email: Email, code: z.string().regex(/^\d{6}$/), platform: z.enum(['ios', 'android', 'web']) })

@Controller('v1/auth/email')
class EmailController {
  constructor(private readonly service: EmailService) {}

  @Post('start')
  @HttpCode(204)
  async start(@Body(new ZodPipe(StartBody)) body: z.infer<typeof StartBody>, @Req() req: Request, @Res({ passthrough: true }) res: Response) {
    try {
      await this.service.start(body.email, body.locale, req.ip ?? '')
    } catch (err) {
      if (err instanceof RateLimited) res.setHeader('Retry-After', String(err.retryAfter))
      throw err
    }
  }

  @Post('verify')
  @HttpCode(200)
  verify(@Body(new ZodPipe(VerifyBody)) body: z.infer<typeof VerifyBody>) {
    return this.service.verify(body.email, body.code, body.platform)
  }
}

@Module({
  imports: [AccountModule],
  controllers: [EmailController],
  providers: [
    EmailService,
    {
      // 테스트 = 메모리 메일함, 운영 = SMTP, SMTP 값이 없으면 null → start가 503 not_configured
      provide: Mailer,
      inject: [Config],
      useFactory: (cfg: Config) => (cfg.nodeEnv === 'test' ? new MemoryMailer() : cfg.mail ? new SmtpMailer(cfg.mail) : null),
    },
  ],
  exports: [Mailer],
})
export class EmailModule {}
