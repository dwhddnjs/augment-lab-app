// /v1/me·로그아웃·탈퇴 (spec/api.md §1 세션·계정). 전부 Bearer 필요
import { Controller, Delete, Get, HttpCode, Module, Post, UseGuards } from '@nestjs/common'
import { SessionGuard, SessionId, UserId } from '../session/session.guard'
import { SessionService } from '../session/session.service'
import { AccountService } from './account.service'

@Controller('v1')
@UseGuards(SessionGuard)
class AccountController {
  constructor(
    private readonly accounts: AccountService,
    private readonly sessions: SessionService,
  ) {}

  /** 이 세션만 지운다(다른 기기는 그대로) */
  @Post('auth/logout')
  @HttpCode(204)
  async logout(@SessionId() sessionId: string) {
    await this.sessions.revokeSession(sessionId)
  }

  @Get('me')
  me(@UserId() userId: string) {
    return this.accounts.me(userId)
  }

  @Delete('me')
  @HttpCode(204)
  async remove(@UserId() userId: string) {
    await this.accounts.deleteUser(userId)
  }
}

@Module({ controllers: [AccountController], providers: [AccountService], exports: [AccountService] })
export class AccountModule {}
