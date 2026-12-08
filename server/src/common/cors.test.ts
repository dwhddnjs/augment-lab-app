import { describe, expect, it } from 'vitest'
import { isAllowedOrigin } from './cors'

const WEB = 'https://augmentlab.pages.dev'

describe('CORS 허용 Origin', () => {
  it('웹 본 주소와 프리뷰', () => {
    expect(isAllowedOrigin(WEB, WEB, false)).toBe(true)
    expect(isAllowedOrigin('https://abc123.augmentlab.pages.dev', WEB, false)).toBe(true)
  })

  it('비슷하지만 다른 주소는 거부', () => {
    expect(isAllowedOrigin('https://evilaugmentlab.pages.dev', WEB, false)).toBe(false)
    expect(isAllowedOrigin('https://augmentlab.pages.dev.evil.com', WEB, false)).toBe(false)
    expect(isAllowedOrigin('http://augmentlab.pages.dev', WEB, false)).toBe(false)
    expect(isAllowedOrigin('https://augmentlab.pages.dev:8443', WEB, false)).toBe(false)
    expect(isAllowedOrigin('https://augmentlab.pages.dev/', WEB, false)).toBe(false)
    expect(isAllowedOrigin('null', WEB, false)).toBe(false)
  })

  it('localhost는 개발에서만', () => {
    expect(isAllowedOrigin('http://localhost:5190', WEB, true)).toBe(true)
    expect(isAllowedOrigin('http://127.0.0.1:5190', WEB, true)).toBe(true)
    expect(isAllowedOrigin('http://localhost:5190', WEB, false)).toBe(false)
    expect(isAllowedOrigin('http://localhost.evil.com', WEB, true)).toBe(false)
  })
})
