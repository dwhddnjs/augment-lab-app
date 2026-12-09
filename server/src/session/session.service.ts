import { Injectable } from '@nestjs/common'
import { Clock } from '../common/clock'
import { Config } from '../config'
import type { Platform } from '../db/generated/enums'
import { PrismaService } from '../db/prisma.service'
import { hashToken, newToken, SESSION_TTL_MS, shouldTouch } from './token'

export type ApiPlatform = 'ios' | 'android' | 'web'
export type Session = { token: string; expiresAt: string; user: { id: string; email: string } }
export type Auth = { userId: string; sessionId: string }

const PLATFORMS: Record<ApiPlatform, Platform> = { ios: 'IOS', android: 'ANDROID', web: 'WEB' }

@Injectable()
export class SessionService {
  constructor(
    private readonly db: PrismaService,
    private readonly clock: Clock,
    private readonly cfg: Config,
  ) {}

  /** 로그인 성공 → 새 세션. 응답 모양은 spec/api.md §2 Session */
  async issueSession(userId: string, platform: ApiPlatform): Promise<Session> {
    const token = newToken()
    const now = this.clock.now()
    const expiresAt = new Date(now.getTime() + SESSION_TTL_MS)
    // 다시 안 쓰여 남은 만료 세션 정리(개인정보처리방침: 마지막 사용 후 90일)
    // ponytail: 로그인 때만 치운다 — 로그인이 뜸하면 그만큼 늦게. 정확한 기한이 필요하면 하루 한 번 크론
    await this.db.session.deleteMany({ where: { expiresAt: { lt: now } } })
    const s = await this.db.session.create({
      data: { userId, platform: PLATFORMS[platform], tokenHash: hashToken(token, this.cfg.sessionPepper), lastUsedAt: now, expiresAt },
      select: { user: { select: { id: true, email: true } } },
    })
    return { token, expiresAt: expiresAt.toISOString(), user: s.user }
  }

  /** Bearer 토큰 → 사용자. 모르거나 만료면 null(만료 행은 이때 지운다) */
  async authenticate(token: string): Promise<Auth | null> {
    const now = this.clock.now()
    const s = await this.db.session.findUnique({ where: { tokenHash: hashToken(token, this.cfg.sessionPepper) } })
    if (!s) return null
    if (s.expiresAt <= now) {
      await this.db.session.deleteMany({ where: { id: s.id } })
      return null
    }
    if (shouldTouch(s.lastUsedAt, now)) {
      await this.db.session.updateMany({
        where: { id: s.id },
        data: { lastUsedAt: now, expiresAt: new Date(now.getTime() + SESSION_TTL_MS) },
      })
    }
    return { userId: s.userId, sessionId: s.id }
  }

  /** 로그아웃 — 이 세션만 지운다 */
  async revokeSession(sessionId: string): Promise<void> {
    await this.db.session.deleteMany({ where: { id: sessionId } })
  }
}
