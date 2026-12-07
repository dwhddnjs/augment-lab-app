import { expect, test } from 'vitest'
import { restoredLocale } from './DataManagePage.tsx'

const file = (data: Record<string, string>) => ({ app: 'augment-lab', version: 1, exportedAt: '', data }) as never

test('restoredLocale: 파일 로케일이 지금 경로와 다를 때만 옮긴다', () => {
  expect(restoredLocale(file({ 'locale:v1': 'en' }), 'ko')).toBe('en')
  expect(restoredLocale(file({ 'locale:v1': 'ko' }), 'en')).toBe('ko')
  expect(restoredLocale(file({ 'locale:v1': 'en' }), 'en')).toBeNull()
  expect(restoredLocale(file({}), 'en')).toBeNull()
})
