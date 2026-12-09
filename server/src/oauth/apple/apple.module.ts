// POST /v1/auth/apple (spec/api.md §1 애플). 탈퇴 때 애플 토큰 취소는 AppleService가 AccountService 훅으로 건다
import { Body, Controller, HttpCode, Module, Post } from '@nestjs/common'
import { z } from 'zod'
import { AccountModule } from '../../account/account.module'
import { ZodPipe } from '../../common/zod.pipe'
import { AppleIo, AppleService } from './apple.service'

const AppleBody = z.object({
  identityToken: z.string().min(1).max(4096),
  authorizationCode: z.string().min(1).max(1024),
  rawNonce: z.string().min(1).max(256),
})

@Controller('v1/auth')
class AppleController {
  constructor(private readonly service: AppleService) {}

  @Post('apple')
  @HttpCode(200)
  apple(@Body(new ZodPipe(AppleBody)) body: z.infer<typeof AppleBody>) {
    return this.service.signIn(body)
  }
}

@Module({ imports: [AccountModule], controllers: [AppleController], providers: [AppleService, AppleIo] })
export class AppleModule {}
