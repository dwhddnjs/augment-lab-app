// 구글 로그인 — 서버 경유 PKCE·ticket (spec/auth.md §3). SDK 없이 서버가 구글과 대화하고 앱·웹엔 1회용 ticket만 준다
import { randomBytes } from 'node:crypto'
import { Injectable, Logger } from '@nestjs/common'
import { createRemoteJWKSet, customFetch, jwtVerify } from 'jose'
import { AccountService } from '../../account/account.service'
import { ApiError } from '../../common/api-error'
import { Clock } from '../../common/clock'
import { Config } from '../../config'
import type { Platform } from '../../db/generated/enums'
import { PrismaService } from '../../db/prisma.service'
import type { ApiPlatform, Session } from '../../session/session.service'
import { SessionService } from '../../session/session.service'
import { hashToken, newToken } from '../../session/token'
import { challengeOf, resolveReturn, sameString } from './pkce'

export const GOOGLE_AUTH_URL = 'https://accounts.google.com/o/oauth2/v2/auth'
export const GOOGLE_TOKEN_URL = 'https://oauth2.googleapis.com/token'
export const GOOGLE_JWKS_URL = 'https://www.googleapis.com/oauth2/v3/certs'

const FLOW_TTL_MS = 10 * 60_000
const TICKET_TTL_MS = 60_000
const PLATFORM: Record<ApiPlatform, Platform> = { ios: 'IOS', android: 'ANDROID', web: 'WEB' }

/** 콜백 실패 때 클라이언트로 보내는 error 값 */
export type GoogleError = 'expired' | 'cancelled' | 'google_failed' | 'email_unverified'

@Injectable()
export class GoogleService {
  /** 구글과의 HTTP(토큰 교환·JWKS). 테스트가 가짜로 바꿔 끼운다 */
  fetch: typeof fetch = (input, init) => globalThis.fetch(input, init)
  private readonly jwks = createRemoteJWKSet(new URL(GOOGLE_JWKS_URL), {
    [customFetch]: (url, init) => this.fetch(url, init),
  })

  constructor(
    private readonly db: PrismaService,
    private readonly clock: Clock,
    private readonly cfg: Config,
    private readonly accounts: AccountService,
    private readonly sessions: SessionService,
  ) {}

  private get google() {
    if (!this.cfg.google) throw new ApiError(503, 'not_configured')
    return this.cfg.google
  }

  private get redirectUri() {
    return `${this.cfg.apiUrl}/v1/auth/google/callback`
  }

  /** 흐름 저장 → 구글 로그인 주소 */
  async start(platform: ApiPlatform, challenge: string, ret: string | undefined): Promise<string> {
    const { clientId } = this.google
    let returnTo: string | null = null
    if (platform === 'web') {
      returnTo = resolveReturn(ret ?? '/', this.cfg.webOrigin, !this.cfg.isProduction)
      if (!returnTo) throw new ApiError(400, 'bad_request')
    }
    const now = this.clock.now()
    const state = randomBytes(32).toString('base64url')
    const googleVerifier = randomBytes(32).toString('base64url')
    // ponytail: 버려진 흐름은 다음 start가 지운다(인덱스 없음 — 표가 작다). 커지면 expires_at 인덱스나 크론
    await this.db.authFlow.deleteMany({ where: { expiresAt: { lt: now } } })
    await this.db.authFlow.create({
      data: {
        state,
        googleVerifier,
        clientChallenge: challenge,
        platform: PLATFORM[platform],
        returnTo,
        expiresAt: new Date(now.getTime() + FLOW_TTL_MS),
      },
    })
    const q = new URLSearchParams({
      client_id: clientId,
      redirect_uri: this.redirectUri,
      response_type: 'code',
      scope: 'openid email',
      state,
      code_challenge: challengeOf(googleVerifier),
      code_challenge_method: 'S256',
    })
    return `${GOOGLE_AUTH_URL}?${q}`
  }

  /** 구글이 돌려보낸 code → 계정 → ticket. 돌아갈 주소(앱 딥링크·웹 return)를 준다 */
  async callback(q: { state?: string; code?: string; error?: string }): Promise<string> {
    const g = this.google
    const flow = q.state ? await this.db.authFlow.findUnique({ where: { state: q.state } }) : null
    if (!flow || flow.ticketHash) throw new ApiError(400, 'bad_request')
    const back = (key: 'ticket' | 'error', value: string) =>
      flow.platform === 'WEB' ? `${flow.returnTo}#${key}=${value}` : `augmentlab://auth?${key}=${value}`
    const fail = async (code: GoogleError) => {
      await this.db.authFlow.deleteMany({ where: { state: flow.state } })
      return back('error', code)
    }

    const now = this.clock.now()
    if (flow.expiresAt <= now) return fail('expired')
    if (q.error || !q.code) return fail('cancelled')

    let claims: { sub: string; email: unknown; email_verified: unknown }
    try {
      claims = await this.verifyIdToken(await this.exchange(q.code, flow.googleVerifier), g.clientId)
    } catch (e) {
      Logger.warn(`구글 교환·검증 실패: ${e instanceof Error ? e.name : 'unknown'}`, 'Google')
      return fail('google_failed')
    }
    if (claims.email_verified !== true || typeof claims.email !== 'string') return fail('email_unverified')

    const userId = await this.accounts.findOrCreateUser({ provider: 'GOOGLE', subject: claims.sub, email: claims.email, emailVerified: true })
    const ticket = newToken()
    const { count } = await this.db.authFlow.updateMany({
      where: { state: flow.state, ticketHash: null },
      data: { userId, ticketHash: hashToken(ticket, this.cfg.sessionPepper), expiresAt: new Date(now.getTime() + TICKET_TTL_MS) },
    })
    if (count !== 1) throw new ApiError(400, 'bad_request')
    return back('ticket', ticket)
  }

  /** ticket + 클라이언트 verifier → 세션. ticket은 맞든 틀리든 한 번 쓰면 사라진다 */
  async redeem(ticket: string, verifier: string): Promise<Session> {
    const invalid = new ApiError(400, 'invalid_ticket')
    const flow = await this.db.authFlow.findUnique({ where: { ticketHash: hashToken(ticket, this.cfg.sessionPepper) } })
    if (!flow) throw invalid
    const { count } = await this.db.authFlow.deleteMany({ where: { state: flow.state } })
    if (count !== 1 || !flow.userId || flow.expiresAt <= this.clock.now()) throw invalid
    if (!sameString(challengeOf(verifier), flow.clientChallenge)) throw invalid
    return this.sessions.issueSession(flow.userId, flow.platform.toLowerCase() as ApiPlatform)
  }

  private async exchange(code: string, codeVerifier: string): Promise<string> {
    const { clientId, clientSecret } = this.google
    const r = await this.fetch(GOOGLE_TOKEN_URL, {
      method: 'POST',
      headers: { 'content-type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({
        code,
        client_id: clientId,
        client_secret: clientSecret,
        redirect_uri: this.redirectUri,
        grant_type: 'authorization_code',
        code_verifier: codeVerifier,
      }),
    })
    if (!r.ok) throw new Error(`token ${r.status}`)
    const body = (await r.json()) as { id_token?: unknown }
    if (typeof body.id_token !== 'string') throw new Error('id_token 없음')
    return body.id_token
  }

  /** 서명(구글 JWKS)·iss·aud·exp */
  private async verifyIdToken(idToken: string, clientId: string) {
    const { payload } = await jwtVerify(idToken, this.jwks, {
      issuer: ['https://accounts.google.com', 'accounts.google.com'],
      audience: clientId,
      currentDate: this.clock.now(),
    })
    if (!payload.sub) throw new Error('sub 없음')
    return { sub: payload.sub, email: payload.email, email_verified: payload.email_verified }
  }
}
