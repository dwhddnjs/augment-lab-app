import { HttpException, NotFoundException } from '@nestjs/common'
import { ThrottlerException } from '@nestjs/throttler'
import { describe, expect, it } from 'vitest'
import { z } from 'zod'
import { ApiError } from './api-error'
import { toApiError } from './error.filter'
import { ZodPipe } from './zod.pipe'

const pair = (e: ApiError) => [e.status, e.code]

describe('오류 → {status, code}', () => {
  it('ApiError는 그대로', () => {
    expect(pair(toApiError(new ApiError(400, 'invalid_code')))).toEqual([400, 'invalid_code'])
  })

  it('Nest 예외는 상태로 코드를 정한다', () => {
    expect(pair(toApiError(new NotFoundException()))).toEqual([404, 'not_found'])
    expect(pair(toApiError(new ThrottlerException()))).toEqual([429, 'rate_limited'])
    expect(pair(toApiError(new HttpException('x', 418)))).toEqual([418, 'bad_request'])
  })

  it('본문 파서 오류', () => {
    expect(pair(toApiError({ status: 413, type: 'entity.too.large' }))).toEqual([413, 'too_large'])
    expect(pair(toApiError({ status: 400, type: 'entity.parse.failed' }))).toEqual([400, 'bad_request'])
  })

  it('모르는 오류는 500 internal(내용을 응답에 싣지 않는다)', () => {
    expect(pair(toApiError(new Error('db password=…')))).toEqual([500, 'internal'])
    expect(pair(toApiError(undefined))).toEqual([500, 'internal'])
  })
})

describe('ZodPipe', () => {
  const pipe = new ZodPipe(z.object({ email: z.string().email() }))

  it('통과하면 파싱 결과', () => {
    expect(pipe.transform({ email: 'a@b.com', extra: 1 })).toEqual({ email: 'a@b.com' })
  })

  it('실패하면 400 bad_request', () => {
    for (const v of [{ email: 'nope' }, {}, null, 'x']) {
      expect(() => pipe.transform(v)).toThrow(expect.objectContaining({ status: 400, code: 'bad_request' }))
    }
  })
})
