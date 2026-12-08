// 모든 오류 → {error:{code}}. 내용(스택)은 서버 로그에만, 이메일·토큰은 찍지 않는다
import { type ArgumentsHost, Catch, type ExceptionFilter, HttpException, Logger } from '@nestjs/common'
import type { Request, Response } from 'express'
import { ApiError } from './api-error'

const CODES: Record<number, string> = {
  400: 'bad_request',
  401: 'unauthorized',
  404: 'not_found',
  405: 'not_found',
  413: 'too_large',
  429: 'rate_limited',
}

export function toApiError(err: unknown): ApiError {
  if (err instanceof ApiError) return err
  if (err instanceof HttpException) {
    const s = err.getStatus()
    return new ApiError(s, CODES[s] ?? (s < 500 ? 'bad_request' : 'internal'))
  }
  // express.json 파서 오류(본문 초과·깨진 JSON)는 status·type을 단다
  const e = err as { status?: number; type?: string }
  if (e?.type === 'entity.too.large') return new ApiError(413, 'too_large')
  if (typeof e?.status === 'number' && e.status >= 400 && e.status < 500) return new ApiError(400, 'bad_request')
  return new ApiError(500, 'internal')
}

export function sendError(err: unknown, req: Request, res: Response) {
  const api = toApiError(err)
  if (api.status === 500) Logger.error(`${req.method} ${req.path}`, err instanceof Error ? err.stack : String(err), 'Error')
  if (api.status === 429 && !res.getHeader('Retry-After')) {
    // throttler는 이름 붙은 제한마다 Retry-After-<이름>을 단다 → 표준 헤더로 모은다
    const waits = res.getHeaderNames().filter((h) => h.startsWith('retry-after-')).map((h) => Number(res.getHeader(h)))
    res.setHeader('Retry-After', String(Math.max(1, ...waits.filter(Number.isFinite))))
  }
  res.status(api.status).json({ error: { code: api.code } })
}

@Catch()
export class ErrorFilter implements ExceptionFilter {
  catch(err: unknown, host: ArgumentsHost) {
    const http = host.switchToHttp()
    sendError(err, http.getRequest(), http.getResponse())
  }
}
