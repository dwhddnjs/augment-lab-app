// 자리(S-01) → S-02: /v1/me·로그아웃·탈퇴
import { Controller, Delete, Get, HttpCode, Module, Post, UseGuards } from '@nestjs/common'
import { notImplemented } from '../common/api-error'
import { SessionGuard } from '../session/session.guard'
import { AccountService } from './account.service'

@Controller('v1')
@UseGuards(SessionGuard)
class AccountController {
  @Post('auth/logout')
  @HttpCode(204)
  logout() {
    return notImplemented()
  }

  @Get('me')
  me() {
    return notImplemented()
  }

  @Delete('me')
  @HttpCode(204)
  remove() {
    return notImplemented()
  }
}

@Module({ controllers: [AccountController], providers: [AccountService], exports: [AccountService] })
export class AccountModule {}
