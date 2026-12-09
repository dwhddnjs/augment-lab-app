// 애플 순수 부분 — client_secret JWT, refresh token 암호화(AES-256-GCM), nonce 해시
import { createCipheriv, createDecipheriv, createHash, randomBytes } from 'node:crypto'
import { importPKCS8, SignJWT } from 'jose'

export const APPLE_ISSUER = 'https://appleid.apple.com'

export const sha256Hex = (s: string) => createHash('sha256').update(s).digest('hex')

/** .p8 키로 ES256 서명한 client_secret. 애플 상한은 6개월 — 부를 때마다 5분짜리로 만든다 */
export async function clientSecret(k: { teamId: string; keyId: string; clientId: string; privateKey: string }, now: Date) {
  const iat = Math.floor(now.getTime() / 1000)
  return new SignJWT({})
    .setProtectedHeader({ alg: 'ES256', kid: k.keyId })
    .setIssuer(k.teamId)
    .setSubject(k.clientId)
    .setAudience(APPLE_ISSUER)
    .setIssuedAt(iat)
    .setExpirationTime(iat + 300)
    .sign(await importPKCS8(k.privateKey, 'ES256'))
}

const key = (b64: string) => {
  const k = Buffer.from(b64, 'base64')
  if (k.length !== 32) throw new Error('APPLE_TOKEN_KEY는 base64 32바이트')
  return k
}

/** → `iv.tag.암호문` (각 base64url) */
export function seal(keyB64: string, plain: string): string {
  const iv = randomBytes(12)
  const c = createCipheriv('aes-256-gcm', key(keyB64), iv)
  const ct = Buffer.concat([c.update(plain, 'utf8'), c.final()])
  return [iv, c.getAuthTag(), ct].map((b) => b.toString('base64url')).join('.')
}

/** 키가 틀리거나 위조됐으면 던진다 */
export function open(keyB64: string, sealed: string): string {
  const [iv, tag, ct] = sealed.split('.').map((p) => Buffer.from(p, 'base64url'))
  if (!iv || !tag || !ct) throw new Error('형식이 틀린 암호문')
  const d = createDecipheriv('aes-256-gcm', key(keyB64), iv)
  d.setAuthTag(tag)
  return Buffer.concat([d.update(ct), d.final()]).toString('utf8')
}
