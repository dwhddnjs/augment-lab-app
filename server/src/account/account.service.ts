// 계정 찾기/만들기·탈퇴 훅 — 시그니처는 S-01이 고정, 내용은 S-02 (spec/auth.md §5)
import { Injectable } from '@nestjs/common'
import { notImplemented } from '../common/api-error'
import type { Provider } from '../db/generated/enums'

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

@Injectable()
export class AccountService {
  protected readonly beforeDelete: BeforeDeleteHook[] = []

  /** (provider, subject) → 같은 검증 이메일 사용자에 연결 → 새로 만들기. 한 트랜잭션, userId를 돌려준다 */
  async findOrCreateUser(_input: IdentityInput): Promise<string> {
    return notImplemented()
  }

  onBeforeDelete(hook: BeforeDeleteHook): void {
    this.beforeDelete.push(hook)
  }
}
