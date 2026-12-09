import { randomBytes } from 'node:crypto'
import { decodeJwt, decodeProtectedHeader, exportPKCS8, exportSPKI, generateKeyPair, importSPKI, jwtVerify } from 'jose'
import { describe, expect, it } from 'vitest'
import { APPLE_ISSUER, clientSecret, open, seal, sha256Hex } from './apple-crypto'

describe('client_secret', () => {
  it('ES256·kid, iss=팀, sub=앱, aud=애플, 5분', async () => {
    const { privateKey, publicKey } = await generateKeyPair('ES256', { extractable: true })
    const now = new Date('2026-12-09T00:00:00Z')
    const jwt = await clientSecret({ teamId: 'TEAM123', keyId: 'KEY456', clientId: 'com.augmentlab', privateKey: await exportPKCS8(privateKey) }, now)
    expect(decodeProtectedHeader(jwt)).toEqual({ alg: 'ES256', kid: 'KEY456' })
    const c = decodeJwt(jwt)
    expect(c).toEqual({ iss: 'TEAM123', sub: 'com.augmentlab', aud: APPLE_ISSUER, iat: now.getTime() / 1000, exp: now.getTime() / 1000 + 300 })
    await jwtVerify(jwt, await importSPKI(await exportSPKI(publicKey), 'ES256'), { currentDate: now })
  })
})

describe('refresh token 암호화', () => {
  const k = randomBytes(32).toString('base64')

  it('왕복, 같은 원문도 매번 다른 암호문', () => {
    const a = seal(k, 'r.abc-123')
    expect(open(k, a)).toBe('r.abc-123')
    expect(seal(k, 'r.abc-123')).not.toBe(a)
    expect(a).not.toContain('abc')
  })

  it('다른 키·위조·형식 오류는 던진다', () => {
    const a = seal(k, 'secret')
    expect(() => open(randomBytes(32).toString('base64'), a)).toThrow()
    const [iv, tag, ct] = a.split('.')
    const flipped = Buffer.from(ct!, 'base64url')
    flipped[0]! ^= 1
    expect(() => open(k, [iv, tag, flipped.toString('base64url')].join('.'))).toThrow()
    expect(() => open(k, 'abc')).toThrow()
    expect(() => seal(randomBytes(16).toString('base64'), 'x')).toThrow(/32바이트/)
  })
})

it('nonce 해시는 sha256 hex', () => {
  expect(sha256Hex('abc')).toBe('ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad')
})
