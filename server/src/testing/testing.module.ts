// 자리(S-01) → S-03: 테스트 메일함. NODE_ENV=test 일 때만 등록된다(운영엔 라우트가 없다)
import { Controller, Get, Module } from '@nestjs/common'
import { notImplemented } from '../common/api-error'

@Controller('test')
class TestingController {
  @Get('mailbox')
  mailbox() {
    return notImplemented()
  }
}

@Module({ controllers: [TestingController] })
export class TestingModule {}
