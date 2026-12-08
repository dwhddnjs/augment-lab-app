import { describe, expect, it } from 'vitest'
import { Config } from './config'

const base = {
  DATABASE_URL: 'postgresql://u:p@localhost:5432/db',
  SESSION_PEPPER: 'x'.repeat(16),
  CODE_PEPPER: 'y'.repeat(16),
  PUBLIC_WEB_ORIGIN: 'https://augmentlab.pages.dev/',
  API_PUBLIC_URL: 'https://api.example.org/',
}

describe('Config', () => {
  it('필수값만으로 뜨고, 선택 기능은 null', () => {
    const c = new Config(base)
    expect(c.nodeEnv).toBe('development')
    expect(c.webOrigin).toBe('https://augmentlab.pages.dev')
    expect(c.apiUrl).toBe('https://api.example.org')
    expect(c.rateLimit).toBe(true)
    expect([c.mail, c.google, c.apple]).toEqual([null, null, null])
  })

  it('필수값이 없거나 pepper가 짧으면 부팅 실패', () => {
    const { DATABASE_URL: _, ...noDb } = base
    expect(() => new Config(noDb)).toThrow()
    expect(() => new Config({ ...base, SESSION_PEPPER: 'short' })).toThrow()
  })

  it('기능별 값이 다 있어야 켜진다', () => {
    expect(new Config({ ...base, SMTP_HOST: 'smtp.gmail.com', SMTP_USER: 'a@gmail.com' }).mail).toBeNull()
    const c = new Config({
      ...base,
      SMTP_HOST: 'smtp.gmail.com',
      SMTP_USER: 'a@gmail.com',
      SMTP_PASS: 'pw',
      APPLE_TEAM_ID: 'T',
      APPLE_KEY_ID: 'K',
      APPLE_PRIVATE_KEY: 'line1\\nline2',
      APPLE_TOKEN_KEY: 'k',
    })
    expect(c.mail).toEqual({ host: 'smtp.gmail.com', port: 587, user: 'a@gmail.com', pass: 'pw', from: 'a@gmail.com' })
    expect(c.apple?.privateKey).toBe('line1\nline2')
    expect(c.apple?.clientId).toBe('com.augmentlab')
  })
})
