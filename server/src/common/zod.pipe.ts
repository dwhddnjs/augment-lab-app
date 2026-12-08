// @Body(new ZodPipe(Schema)) — 검증 실패는 400 bad_request(어느 필드인지는 알려 주지 않는다)
import type { PipeTransform } from '@nestjs/common'
import type { z } from 'zod'
import { ApiError } from './api-error'

export class ZodPipe<T extends z.ZodType> implements PipeTransform<unknown, z.infer<T>> {
  constructor(private readonly schema: T) {}

  transform(value: unknown): z.infer<T> {
    const r = this.schema.safeParse(value)
    if (!r.success) throw new ApiError(400, 'bad_request')
    return r.data
  }
}
