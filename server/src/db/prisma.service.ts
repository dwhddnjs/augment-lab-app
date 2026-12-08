import { Injectable, type OnModuleDestroy } from '@nestjs/common'
import { PrismaPg } from '@prisma/adapter-pg'
import { Config } from '../config'
import { PrismaClient } from './generated/client'

@Injectable()
export class PrismaService extends PrismaClient implements OnModuleDestroy {
  constructor(cfg: Config) {
    super({ adapter: new PrismaPg({ connectionString: cfg.databaseUrl }) })
  }

  async onModuleDestroy() {
    await this.$disconnect()
  }
}
