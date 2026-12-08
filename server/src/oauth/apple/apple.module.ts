// 자리(S-01) → S-05: 애플 로그인·탈퇴 때 토큰 취소
import { Controller, Module, Post } from '@nestjs/common'
import { AccountModule } from '../../account/account.module'
import { notImplemented } from '../../common/api-error'

@Controller('v1/auth')
class AppleController {
  @Post('apple')
  apple() {
    return notImplemented()
  }
}

@Module({ imports: [AccountModule], controllers: [AppleController] })
export class AppleModule {}
