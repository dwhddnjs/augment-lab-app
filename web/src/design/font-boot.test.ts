import { expect, test } from 'vitest'
import { fontBootScript } from './font-boot.ts'

function run(userAgent: string): string | undefined {
  const documentElement = { dataset: {} as Record<string, string> }
  new Function('navigator', 'document', fontBootScript)({ userAgent }, { documentElement })
  return documentElement.dataset.font
}

test('Windows·Linux만 Pretendard', () => {
  expect(run('Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140')).toBe('pretendard')
  expect(run('Mozilla/5.0 (X11; Linux x86_64) Firefox/140')).toBe('pretendard')
  expect(run('Mozilla/5.0 (Linux; Android 15; Pixel 9) Chrome/140 Mobile')).toBeUndefined()
  expect(run('Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605')).toBeUndefined()
  expect(run('Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) Safari/604')).toBeUndefined()
})
