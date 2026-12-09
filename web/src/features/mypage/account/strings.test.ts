import { expect, test } from 'vitest'
import { ApiError } from '../../../infra/api/client.ts'
import { errorText, L } from './strings.ts'

test('오류 → 문구', () => {
  const t = L.t('ko')
  expect(errorText(t, new ApiError(400, 'invalid_code'))).toBe(t('invalid_code'))
  expect(errorText(t, new ApiError(429, 'rate_limited', 42))).toBe('요청이 너무 잦아요. 42초 뒤에 다시 시도해 주세요.')
  expect(errorText(t, new ApiError(429, 'rate_limited'))).toBe(t('rate_limited_soon'))
  expect(errorText(t, new ApiError(0, 'network'))).toBe(t('network'))
  expect(errorText(t, 'email_unverified')).toBe(t('email_unverified'))
  expect(errorText(t, 'expired')).toBe(t('expired_flow'))
  expect(errorText(t, new ApiError(400, 'invalid_ticket'))).toBe(t('expired_flow'))
  expect(errorText(t, 'cancelled')).toBeNull()
  expect(errorText(t, new ApiError(500, 'internal'))).toBe(t('unknown'))
  expect(errorText(t, new Error('boom'))).toBe(t('unknown'))
  expect(errorText(L.t('en'), new ApiError(429, 'rate_limited', 5))).toBe('Too many requests. Try again in 5 seconds.')
})

