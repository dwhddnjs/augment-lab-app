/** 이메일 정규화 — 앞뒤 공백 제거 + 소문자. 지메일 점·`+` 규칙은 건드리지 않는다(spec/auth.md §2) */
export const normalizeEmail = (email: string) => email.trim().toLowerCase()
