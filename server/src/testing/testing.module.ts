// 테스트 메일함 — NODE_ENV=test 일 때만 등록된다(app.module). 운영엔 라우트가 없다
import { Controller, Get, Inject, Module, Query } from '@nestjs/common'
import { normalizeEmail } from '../account/normalize'
import { ApiError } from '../common/api-error'
import { EmailModule } from '../email/email.module'
import { Mailer, MemoryMailer } from '../email/mailer'

@Controller('test')
class TestingController {
  constructor(@Inject(Mailer) private readonly mailer: Mailer | null) {}

  /** 그 주소로 간 마지막 메일 → {subject, text, code} */
  @Get('mailbox')
  mailbox(@Query('email') email = '') {
    const mail = this.mailer instanceof MemoryMailer ? this.mailer.last(normalizeEmail(email)) : undefined
    if (!mail) throw new ApiError(404, 'not_found')
    return { subject: mail.subject, text: mail.text, code: /\d{6}/.exec(mail.subject)?.[0] ?? null }
  }
}

@Module({ imports: [EmailModule], controllers: [TestingController] })
export class TestingModule {}
