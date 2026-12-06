import { describe, expect, it } from 'vitest'
import { createKv } from './kv.ts'

function memory() {
  const m = new Map<string, string>()
  return {
    getItem: (k: string) => m.get(k) ?? null,
    setItem: (k: string, v: string) => void m.set(k, v),
    removeItem: (k: string) => void m.delete(k),
  }
}

describe('kv', () => {
  it('읽기·쓰기·지우기', () => {
    const s = memory()
    const kv2 = createKv(() => s)
    expect(kv2.get('x')).toEqual({ ok: true, value: null })
    expect(kv2.set('builds:v1', '[]').ok).toBe(true)
    expect(kv2.get('builds:v1')).toEqual({ ok: true, value: '[]' })
    expect(kv2.remove('builds:v1').ok).toBe(true)
    expect(kv2.get('builds:v1')).toEqual({ ok: true, value: null })
  })

  it('용량 초과는 던지지 않고 실패로 돌려준다', () => {
    const quota = { ...memory(), setItem: () => { throw new DOMException('full', 'QuotaExceededError') } }
    const r = createKv(() => quota).set('k', 'v')
    expect(r.ok).toBe(false)
    if (!r.ok) expect((r.error as DOMException).name).toBe('QuotaExceededError')
  })

  it('저장소가 없으면(서버·접근 거부) 실패', () => {
    expect(createKv(() => undefined).get('k').ok).toBe(false)
  })

  it('storage 이벤트: 같은 키와 clear만 알린다', () => {
    const target = new EventTarget()
    let n = 0
    const off = createKv(memory, target).subscribe('theme:v1', () => n++)
    const fire = (key: string | null) => target.dispatchEvent(Object.assign(new Event('storage'), { key }))
    fire('theme:v1')
    fire('locale:v1')
    fire(null)
    off()
    fire('theme:v1')
    expect(n).toBe(2)
  })
})
