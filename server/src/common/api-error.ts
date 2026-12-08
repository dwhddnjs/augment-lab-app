// 2xx가 아닌 응답은 전부 이것 → 본문 {error:{code}} (spec/api.md §0)
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
  ) {
    super(code)
  }
}

/** 모듈 자리(S-01 스텁) — 각 작업이 채우면 사라진다 */
export const notImplemented = (): never => {
  throw new ApiError(501, 'not_implemented')
}
