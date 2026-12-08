// 자리(S-01) → S-06: 빌드 동기화 (spec/sync.md)
import { Controller, Module, Post, UseGuards } from '@nestjs/common'
import { notImplemented } from '../common/api-error'
import { SessionGuard } from '../session/session.guard'

@Controller('v1')
@UseGuards(SessionGuard)
class SyncController {
  @Post('sync')
  sync() {
    return notImplemented()
  }
}

@Module({ controllers: [SyncController] })
export class SyncModule {}
