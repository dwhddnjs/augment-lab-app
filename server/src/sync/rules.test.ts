import { describe, expect, it } from 'vitest'
import { checkPut, MAX_BUILD_BYTES, SyncRequest } from './rules'

const ok = { id: 'mf3k2x1a-4h7k2p', mode: 'aram', createdAt: '2026-12-09T00:00:00.000Z' }

describe('checkPut', () => {
  it('통과하면 받은 JSON 그대로(모르는 필드 보존)', () => {
    const put = { ...ok, future: { x: 1 } }
    expect(checkPut(put)).toEqual({ id: ok.id, payload: put })
  })

  it('invalid — 객체가 아님·id 1~64자 문자열 아님·createdAt 문자열 아님', () => {
    for (const put of [null, 'x', 1, [ok]]) expect(checkPut(put)).toEqual({ id: null, code: 'invalid' })
    expect(checkPut({ ...ok, id: 7 })).toEqual({ id: null, code: 'invalid' })
    expect(checkPut({ ...ok, id: '' })).toEqual({ id: '', code: 'invalid' })
    expect(checkPut({ ...ok, id: 'a'.repeat(65) })).toEqual({ id: 'a'.repeat(65), code: 'invalid' })
    expect(checkPut({ ...ok, id: 'a'.repeat(64) })).toMatchObject({ id: 'a'.repeat(64), payload: expect.anything() })
    expect(checkPut({ id: ok.id })).toEqual({ id: ok.id, code: 'invalid' })
    expect(checkPut({ ...ok, createdAt: 1 })).toEqual({ id: ok.id, code: 'invalid' })
  })

  it('too_large — JSON 직렬화 8KB 초과(UTF-8 바이트)', () => {
    const base = Buffer.byteLength(JSON.stringify({ ...ok, pad: '' }))
    const fit = { ...ok, pad: 'x'.repeat(MAX_BUILD_BYTES - base) }
    expect(checkPut(fit)).toMatchObject({ payload: fit })
    expect(checkPut({ ...ok, pad: 'x'.repeat(MAX_BUILD_BYTES - base + 1) })).toEqual({ id: ok.id, code: 'too_large' })
    expect(checkPut({ ...ok, pad: '가'.repeat(3000) })).toEqual({ id: ok.id, code: 'too_large' }) // 3바이트 × 3000
  })
})

describe('SyncRequest', () => {
  it('cursor ≥ 0 정수, puts ≤ 200, dels ≤ 2,000 문자열', () => {
    expect(SyncRequest.safeParse({ cursor: 0, puts: [], dels: [] }).success).toBe(true)
    expect(SyncRequest.safeParse({ cursor: 0, puts: Array(200).fill(ok), dels: Array(2000).fill('x') }).success).toBe(true)
    for (const bad of [
      { cursor: -1, puts: [], dels: [] },
      { cursor: 1.5, puts: [], dels: [] },
      { cursor: '1', puts: [], dels: [] },
      { cursor: 0, puts: Array(201).fill(ok), dels: [] },
      { cursor: 0, puts: [], dels: Array(2001).fill('x') },
      { cursor: 0, puts: [], dels: [1] },
      { cursor: 0, puts: [] },
    ]) {
      expect(SyncRequest.safeParse(bad).success).toBe(false)
    }
  })
})
