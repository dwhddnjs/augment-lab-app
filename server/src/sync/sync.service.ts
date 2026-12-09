// POST /v1/sync 한 번 = 한 트랜잭션 (spec/sync.md §2 1~7)
import { Injectable } from '@nestjs/common'
import { ApiError } from '../common/api-error'
import { Clock } from '../common/clock'
import { Prisma } from '../db/generated/client'
import { PrismaService } from '../db/prisma.service'
import { type Change, checkPut, MAX_ALIVE_BUILDS, type Rejected, type SyncRequest, type SyncResponse } from './rules'

@Injectable()
export class SyncService {
  constructor(
    private readonly db: PrismaService,
    private readonly clock: Clock,
  ) {}

  sync(userId: string, req: SyncRequest): Promise<SyncResponse> {
    return this.db.$transaction(async (tx) => {
      // 1. 같은 사용자의 sync는 줄을 선다 — 동시 요청에서 변경을 놓치지 않게
      const [u] = await tx.$queryRaw<{ build_rev: bigint }[]>`SELECT build_rev FROM users WHERE id = ${userId}::uuid FOR UPDATE`
      if (!u) throw new ApiError(401, 'unauthorized') // 방금 탈퇴
      const start = BigInt(u.build_rev)
      const cursor = BigInt(req.cursor)

      // 2. 서버 DB를 백업에서 되돌린 경우
      if (cursor > start) return { cursor: Number(start), changes: [], rejected: [], reset: true }

      const checked = req.puts.map(checkPut)
      const ids = [...new Set([...checked.flatMap((c) => (c.id === null ? [] : [c.id])), ...req.dels])]
      const rows = await tx.build.findMany({ where: { userId, id: { in: ids } }, select: { id: true, deletedAt: true } })
      const alive = new Map(rows.map((r) => [r.id, r.deletedAt === null]))
      let aliveCount = await tx.build.count({ where: { userId, deletedAt: null } })
      let rev = start
      const touched = new Set<string>()
      const rejected: Rejected[] = []

      // 3·4. puts — 없으면 넣고, 지운 표시면 되살리고, 살아 있으면 그대로(불변)
      for (const c of checked) {
        if ('code' in c) {
          if (c.id !== null) rejected.push({ id: c.id, code: c.code })
          continue
        }
        if (alive.get(c.id)) continue
        if (aliveCount >= MAX_ALIVE_BUILDS) {
          rejected.push({ id: c.id, code: 'limit' })
          continue
        }
        rev += 1n
        const payload = c.payload as Prisma.InputJsonObject
        await tx.build.upsert({
          where: { userId_id: { userId, id: c.id } },
          create: { userId, id: c.id, payload, rev },
          update: { payload, rev, deletedAt: null },
        })
        alive.set(c.id, true)
        aliveCount += 1
        touched.add(c.id)
      }

      // 5. dels — 살아 있는 것만 지운 표시로. 모르는 id로 표시를 만들지 않는다
      const now = this.clock.now()
      for (const id of req.dels) {
        if (!alive.get(id)) continue
        rev += 1n
        await tx.build.update({
          where: { userId_id: { userId, id } },
          data: { deletedAt: now, payload: Prisma.DbNull, rev },
        })
        alive.set(id, false)
        aliveCount -= 1
        touched.add(id)
      }
      if (rev !== start) await tx.user.update({ where: { id: userId }, data: { buildRev: rev } })

      // 6. cursor 이후 바뀐 것(rev 순), 이번 요청이 바꾼 id는 빼고, cursor 0이면 살아 있는 것만
      const changed = await tx.build.findMany({
        where: { userId, rev: { gt: cursor }, id: { notIn: [...touched] }, ...(cursor === 0n ? { deletedAt: null } : {}) },
        orderBy: { rev: 'asc' },
        select: { id: true, payload: true, deletedAt: true },
      })
      const changes: Change[] = changed.map((b) => (b.deletedAt ? { id: b.id, deleted: true } : { id: b.id, build: b.payload }))

      // 7.
      return { cursor: Number(rev), changes, rejected, reset: false }
    })
  }
}
