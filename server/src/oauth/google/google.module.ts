// 구글 로그인 (spec/api.md §1 구글, auth.md §3)
import { Body, Controller, Get, HttpCode, Module, Post, Query, Res } from '@nestjs/common'
import type { Response } from 'express'
import { z } from 'zod'
import { AccountModule } from '../../account/account.module'
import { ZodPipe } from '../../common/zod.pipe'
import { GoogleService } from './google.service'
import { isChallenge } from './pkce'

const StartQuery = z.object({
  platform: z.enum(['ios', 'android', 'web']),
  challenge: z.string().refine(isChallenge),
  return: z.string().optional(),
})
const CallbackQuery = z.object({ state: z.string().max(100).optional(), code: z.string().max(2048).optional(), error: z.string().optional() })
const TicketBody = z.object({ ticket: z.string().min(1).max(100), verifier: z.string().regex(/^[A-Za-z0-9._~-]{43,128}$/) })

@Controller('v1/auth')
class GoogleController {
  constructor(private readonly google: GoogleService) {}

  @Get('google/start')
  async start(@Query(new ZodPipe(StartQuery)) q: z.infer<typeof StartQuery>, @Res() res: Response) {
    res.redirect(302, await this.google.start(q.platform, q.challenge, q.return))
  }

  @Get('google/callback')
  async callback(@Query(new ZodPipe(CallbackQuery)) q: z.infer<typeof CallbackQuery>, @Res() res: Response) {
    res.redirect(302, await this.google.callback(q))
  }

  @Post('ticket')
  @HttpCode(200)
  ticket(@Body(new ZodPipe(TicketBody)) b: z.infer<typeof TicketBody>) {
    return this.google.redeem(b.ticket, b.verifier)
  }
}

@Module({ imports: [AccountModule], controllers: [GoogleController], providers: [GoogleService] })
export class GoogleModule {}
