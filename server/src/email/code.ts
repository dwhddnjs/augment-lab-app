// 이메일 코드의 순수 부분 — 만들기·HMAC·비교·메일 문구·속도 제한 (spec/auth.md §2)
import { createHash, createHmac, randomInt, timingSafeEqual } from 'node:crypto'

export const CODE_TTL_MS = 10 * 60 * 1000
export const MAX_ATTEMPTS = 5
export const DAILY_MAIL_LIMIT = 400

/** 암호학적 난수 6자리, 앞자리 0 허용 */
export const newCode = () => String(randomInt(0, 1_000_000)).padStart(6, '0')

/** DB엔 이것만 — 6자리는 그냥 해시면 100만 번 돌려 바로 풀린다 */
export const codeHmac = (pepper: string, email: string, code: string) => createHmac('sha256', pepper).update(`${email}:${code}`).digest('hex')

/** 상수 시간 비교 */
export const sameHmac = (a: string, b: string) => a.length === b.length && timingSafeEqual(Buffer.from(a), Buffer.from(b))

/** 로그에 이메일 대신 */
export const emailTag = (email: string) => createHash('sha256').update(email).digest('hex').slice(0, 8)

/** 한국 날짜(하루 한도는 KST 자정에 초기화) */
export const kstDay = (now: Date) => new Date(now.getTime() + 9 * 60 * 60 * 1000).toISOString().slice(0, 10)

export type Locale = 'ko' | 'en'

/** 제목에 코드 — iOS 키보드 자동 채우기 */
export function mailText(locale: Locale, code: string) {
  return locale === 'ko'
    ? {
        subject: `증강연구소 로그인 코드 ${code}`,
        text: `로그인 코드: ${code}\n\n10분 동안 쓸 수 있습니다.\n요청하지 않았다면 이 메일은 무시해 주세요.\n\n증강연구소`,
      }
    : {
        subject: `Augment Lab sign-in code ${code}`,
        text: `Your sign-in code: ${code}\n\nIt expires in 10 minutes.\nIf you didn't request this, you can ignore this email.\n\nAugment Lab`,
      }
}

/**
 * 키별 슬라이딩 윈도 — take()가 0이면 통과(기록됨), 아니면 다시 해도 되는 때까지 초.
 * ponytail: 프로세스 메모리(서버 1대). 재시작하면 초기화된다 — 여러 대가 되면 DB·Redis로
 */
export class Limiter {
  private readonly hits = new Map<string, number[]>()

  constructor(private readonly rules: Array<[windowMs: number, max: number]>) {}

  take(key: string, now: number): number {
    const longest = Math.max(...this.rules.map(([w]) => w))
    const list = (this.hits.get(key) ?? []).filter((t) => t > now - longest)
    let wait = 0
    for (const [w, max] of this.rules) {
      const inWindow = list.filter((t) => t > now - w)
      if (inWindow.length >= max) wait = Math.max(wait, Math.ceil((inWindow[inWindow.length - max]! + w - now) / 1000))
    }
    if (wait === 0) list.push(now)
    this.hits.set(key, list)
    if (this.hits.size > 10_000) for (const [k, v] of this.hits) if (!v.some((t) => t > now - longest)) this.hits.delete(k)
    return wait
  }
}
