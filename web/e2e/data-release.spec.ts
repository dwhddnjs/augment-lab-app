// W-73: 앱용 게임 데이터(spec data-release.md §1)가 Pages 규칙대로 나간다 — 캐시 헤더가 겹쳐 합쳐지지 않는지까지.
import { expect, test } from '@playwright/test'

test('manifest·해시 파일·헤더', async ({ request }) => {
  const res = await request.get('/data/v1/manifest.json')
  expect(res.status()).toBe(200)
  expect(res.headers()['cache-control']).toBe('no-cache')
  expect(res.headers()['access-control-allow-origin']).toBe('*')
  const m = (await res.json()) as { format: number; files: Record<string, { path: string; size: number }> }
  expect(m.format).toBe(1)
  expect(Object.keys(m.files)).toHaveLength(15)

  const f = m.files['augments.ko.json']!
  const blob = await request.get(f.path)
  expect(blob.status()).toBe(200)
  expect(blob.headers()['cache-control']).toBe('public, max-age=31536000, immutable')
  expect(blob.headers()['access-control-allow-origin']).toBe('*')
  expect((await blob.body()).length).toBe(f.size)
})
