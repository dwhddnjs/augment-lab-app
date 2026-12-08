// 자리(S-01) → S-04: 구글 로그인(서버 경유 PKCE·ticket)
import { Controller, Get, Module, Post } from '@nestjs/common'
import { AccountModule } from '../../account/account.module'
import { notImplemented } from '../../common/api-error'

@Controller('v1/auth')
class GoogleController {
  @Get('google/start')
  start() {
    return notImplemented()
  }

  @Get('google/callback')
  callback() {
    return notImplemented()
  }

  @Post('ticket')
  ticket() {
    return notImplemented()
  }
}

@Module({ imports: [AccountModule], controllers: [GoogleController] })
export class GoogleModule {}
