// POST /v1/sync (spec/sync.md, api.md §1 동기화). Bearer 필요
import { Body, Controller, HttpCode, Module, Post, UseGuards } from '@nestjs/common'
import { ZodPipe } from '../common/zod.pipe'
import { SessionGuard, UserId } from '../session/session.guard'
import { SyncRequest } from './rules'
import { SyncService } from './sync.service'

@Controller('v1')
@UseGuards(SessionGuard)
class SyncController {
  constructor(private readonly service: SyncService) {}

  @Post('sync')
  @HttpCode(200)
  sync(@UserId() userId: string, @Body(new ZodPipe(SyncRequest)) body: SyncRequest) {
    return this.service.sync(userId, body)
  }
}

@Module({ controllers: [SyncController], providers: [SyncService] })
export class SyncModule {}
