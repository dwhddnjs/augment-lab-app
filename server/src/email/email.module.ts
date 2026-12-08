// 자리(S-01) → S-03: 이메일 코드 로그인
import { Controller, HttpCode, Module, Post } from '@nestjs/common'
import { AccountModule } from '../account/account.module'
import { notImplemented } from '../common/api-error'

@Controller('v1/auth/email')
class EmailController {
  @Post('start')
  @HttpCode(204)
  start() {
    return notImplemented()
  }

  @Post('verify')
  verify() {
    return notImplemented()
  }
}

@Module({ imports: [AccountModule], controllers: [EmailController] })
export class EmailModule {}
