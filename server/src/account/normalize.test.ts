import { describe, expect, it } from 'vitest'
import { normalizeEmail } from './normalize'

describe('normalizeEmail', () => {
  it('공백 제거·소문자', () => {
    expect(normalizeEmail('  A.B+Tag@Gmail.COM \n')).toBe('a.b+tag@gmail.com')
  })

  it('점·+는 그대로(다른 주소로 본다)', () => {
    expect(normalizeEmail('ab@gmail.com')).not.toBe(normalizeEmail('a.b@gmail.com'))
  })

  it('이미 정규화된 값은 그대로', () => {
    expect(normalizeEmail('a@b.com')).toBe('a@b.com')
  })
})
