import { Controller, Get } from '@nestjs/common'
import { PrismaService } from '../db/prisma.service'

@Controller()
export class HealthController {
  constructor(private readonly db: PrismaService) {}

  /** 모니터링·배포 확인 — DB까지 살아 있어야 200 */
  @Get('healthz')
  async health() {
    await this.db.$queryRaw`SELECT 1`
    return { ok: true }
  }
}
