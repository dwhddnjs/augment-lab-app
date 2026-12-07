import { createMemoryHistory, createRouter } from '@tanstack/react-router'
import { expect, it } from 'vitest'
import { routeTree } from '../../routeTree.gen.ts'
import { localeSwitch } from './settings.ts'

it('언어를 바꾸면 같은 화면의 다른 로케일 경로로 간다(검색·해시 유지)', async () => {
  const cases = [
    ['/tierlist?q=1#h', 'en', '/en/tierlist?q=1#h'],
    ['/en/tierlist/ahri', 'ko', '/tierlist/ahri'],
    ['/', 'en', '/en'],
    ['/en', 'ko', '/'],
    ['/en/home', 'en', '/en/home'],
  ] as const
  for (const [start, next, want] of cases) {
    const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: [start] }) })
    await router.load()
    expect(router.buildLocation(localeSwitch(next)).href).toBe(want)
  }
})
