// 계정 찾기/만들기·탈퇴 (spec/auth.md §5·§6). 같은 검증 이메일 = 같은 계정
import { Injectable, Logger } from '@nestjs/common'
import { ApiError } from '../common/api-error'
import { Prisma } from '../db/generated/client'
import type { Provider } from '../db/generated/enums'
import { PrismaService } from '../db/prisma.service'
import { normalizeEmail } from './normalize'

export type IdentityInput = {
  provider: Provider
  /** 그 회사의 사용자 번호. 이메일 코드는 정규화한 이메일 */
  subject: string
  /** 애플은 첫 로그인 뒤로 없을 수 있다 */
  email: string | null
  emailVerified: boolean
}

/** 탈퇴 직전에 부른다(S-05 애플 토큰 취소). 실패해도 탈퇴는 진행 */
export type BeforeDeleteHook = (userId: string) => Promise<void>

export type Me = { id: string; email: string; providers: string[] }

type Tx = Prisma.TransactionClient

@Injectable()
export class AccountService {
  protected readonly beforeDelete: BeforeDeleteHook[] = []

  constructor(private readonly db: PrismaService) {}

  /**
   * ① (provider, subject)로 찾은 identity의 사용자 → ② 같은 검증 이메일 사용자에 identity 추가 → ③ 새 사용자.
   * 이메일이 없거나 검증 안 됐으면 ①만 — 없으면 409 email_unverified(남의 계정에 붙지 않게).
   * 같은 사람이 동시에 두 번 가입하면 unique 위반 → 다시 찾아 같은 사용자를 돌려준다.
   */
  async findOrCreateUser(input: IdentityInput): Promise<string> {
    const email = input.email === null ? null : normalizeEmail(input.email)
    const attempt = () => this.db.$transaction((tx) => this.link(tx, input, email))
    try {
      return await attempt()
    } catch (e) {
      if (e instanceof Prisma.PrismaClientKnownRequestError && e.code === 'P2002') return attempt()
      throw e
    }
  }

  private async link(tx: Tx, input: IdentityInput, email: string | null): Promise<string> {
    const found = await tx.identity.findUnique({
      where: { provider_subject: { provider: input.provider, subject: input.subject } },
      select: { userId: true },
    })
    if (found) return found.userId
    if (!email || !input.emailVerified) throw new ApiError(409, 'email_unverified')

    const identity = { provider: input.provider, subject: input.subject, email }
    const user = await tx.user.findUnique({ where: { email }, select: { id: true } })
    if (user) {
      await tx.identity.create({ data: { ...identity, userId: user.id } })
      return user.id
    }
    const created = await tx.user.create({ data: { email, identities: { create: identity } }, select: { id: true } })
    return created.id
  }

  onBeforeDelete(hook: BeforeDeleteHook): void {
    this.beforeDelete.push(hook)
  }

  async me(userId: string): Promise<Me> {
    const u = await this.db.user.findUniqueOrThrow({
      where: { id: userId },
      select: { id: true, email: true, identities: { select: { provider: true }, orderBy: { createdAt: 'asc' } } },
    })
    const providers = [...new Set(u.identities.map((i) => i.provider.toLowerCase()))]
    return { id: u.id, email: u.email, providers }
  }

  /** 탈퇴 — 훅(애플 취소 등) → users 삭제. identities·sessions·builds·auth_flows는 DB가 cascade로 지운다 */
  async deleteUser(userId: string): Promise<void> {
    for (const hook of this.beforeDelete) {
      try {
        await hook(userId)
      } catch (e) {
        Logger.warn(`탈퇴 훅 실패: ${e instanceof Error ? e.message : String(e)}`, 'Account')
      }
    }
    await this.db.user.deleteMany({ where: { id: userId } })
  }
}
