// 애플 로그인(iOS) — identityToken 검증 → 계정 → 첫 연결이면 refresh token 보관, 탈퇴 때 취소 (spec/auth.md §4)
import { Injectable, Logger } from '@nestjs/common'
import { createRemoteJWKSet, type JWTVerifyGetKey, jwtVerify } from 'jose'
import { AccountService } from '../../account/account.service'
import { ApiError } from '../../common/api-error'
import { Clock } from '../../common/clock'
import { Config } from '../../config'
import { PrismaService } from '../../db/prisma.service'
import { type Session, SessionService } from '../../session/session.service'
import { APPLE_ISSUER, clientSecret, open, seal, sha256Hex } from './apple-crypto'

/** 바깥(애플)과 닿는 곳 — 테스트는 이 두 필드를 바꿔 끼운다 */
@Injectable()
export class AppleIo {
  fetch: typeof fetch = (...a) => fetch(...a)
  jwks: JWTVerifyGetKey = createRemoteJWKSet(new URL(`${APPLE_ISSUER}/auth/keys`))
}

export type AppleLogin = { identityToken: string; authorizationCode: string; rawNonce: string }

@Injectable()
export class AppleService {
  private readonly log = new Logger('Apple')

  constructor(
    private readonly cfg: Config,
    private readonly clock: Clock,
    private readonly db: PrismaService,
    private readonly io: AppleIo,
    private readonly accounts: AccountService,
    private readonly sessions: SessionService,
  ) {
    accounts.onBeforeDelete((userId) => this.revoke(userId))
  }

  private get apple() {
    if (!this.cfg.apple) throw new ApiError(503, 'not_configured')
    return this.cfg.apple
  }

  async signIn(body: AppleLogin): Promise<Session> {
    const apple = this.apple
    const claims = await jwtVerify(body.identityToken, this.io.jwks, {
      issuer: APPLE_ISSUER,
      audience: apple.clientId,
      currentDate: this.clock.now(),
      algorithms: ['RS256'],
    }).then(
      (r) => r.payload,
      () => null,
    )
    if (!claims?.sub || claims.nonce !== sha256Hex(body.rawNonce)) throw new ApiError(400, 'invalid_token')

    const email = typeof claims.email === 'string' ? claims.email : null
    const verified = claims.email_verified === true || claims.email_verified === 'true'
    const userId = await this.accounts
      .findOrCreateUser({ provider: 'APPLE', subject: claims.sub, email, emailVerified: verified })
      // 이메일은 첫 로그인 토큰에만 온다 — 없는데 연결도 없으면 사용자가 앱 연결을 끊고 다시 해야 한다
      .catch((e: unknown) => {
        throw e instanceof ApiError && e.status === 409 && !email ? new ApiError(400, 'invalid_token') : e
      })

    const identity = await this.db.identity.findUniqueOrThrow({ where: { provider_subject: { provider: 'APPLE', subject: claims.sub } } })
    if (!identity.appleRefreshToken) await this.keepRefreshToken(identity.id, body.authorizationCode)
    return this.sessions.issueSession(userId, 'ios')
  }

  /** 실패해도 로그인은 진행(로그만) — 다음 로그인 때 다시 시도한다 */
  private async keepRefreshToken(identityId: string, code: string) {
    try {
      const r = await this.call('token', { code, grant_type: 'authorization_code' })
      const { refresh_token } = (await r.json()) as { refresh_token?: string }
      if (!refresh_token) throw new Error('refresh_token 없음')
      await this.db.identity.update({ where: { id: identityId }, data: { appleRefreshToken: seal(this.apple.tokenKey, refresh_token) } })
    } catch (e) {
      this.log.warn(`code 교환 실패: ${e instanceof Error ? e.message : String(e)}`)
    }
  }

  /** 탈퇴 직전 — 애플 앱 연결 취소(App Store 필수). 실패는 AccountService가 로그만 남기고 탈퇴를 계속한다 */
  private async revoke(userId: string) {
    if (!this.cfg.apple) return
    const rows = await this.db.identity.findMany({ where: { userId, provider: 'APPLE', appleRefreshToken: { not: null } } })
    for (const row of rows) {
      await this.call('revoke', { token: open(this.apple.tokenKey, row.appleRefreshToken!), token_type_hint: 'refresh_token' })
    }
  }

  private async call(path: 'token' | 'revoke', params: Record<string, string>) {
    const apple = this.apple
    const r = await this.io.fetch(`${APPLE_ISSUER}/auth/${path}`, {
      method: 'POST',
      headers: { 'content-type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({ client_id: apple.clientId, client_secret: await clientSecret(apple, this.clock.now()), ...params }),
    })
    // 애플 오류 본문엔 토큰이 없다 — 상태 코드만
    if (!r.ok) throw new Error(`애플 /auth/${path} ${r.status}`)
    return r
  }
}
