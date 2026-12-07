import { expect, test } from 'vitest'
import { appRoute, draftMayLeaveTo, shellKind, tabOf } from './AppShell.tsx'

test('appRoute: /en 접두어·끝 슬래시를 뗀다', () => {
  expect(appRoute('/')).toBe('/')
  expect(appRoute('/en')).toBe('/')
  expect(appRoute('/en/')).toBe('/')
  expect(appRoute('/en/tierlist/ahri')).toBe('/tierlist/ahri')
  expect(appRoute('/home/')).toBe('/home')
  expect(appRoute('/english')).toBe('/english')
})

test('shellKind: 드래프트·404·탭바 없는 화면·탭 화면', () => {
  expect(shellKind('/draft/aram')).toBe('draft')
  expect(shellKind('/draft/items')).toBe('draft')
  expect(shellKind('/404')).toBe('bare')
  expect(shellKind('/')).toBe('top')
  expect(shellKind('/build')).toBe('top')
  for (const r of ['/home', '/builds', '/tierlist', '/tierlist/ahri', '/augments', '/augments/x', '/mypage', '/mypage/data']) expect(shellKind(r)).toBe('tabs')
})

test('tabOf: 내 빌드는 메인 탭, 증강 도감은 탭 없음', () => {
  expect(tabOf('/home')).toBe('home')
  expect(tabOf('/builds')).toBe('home')
  expect(tabOf('/tierlist/ahri')).toBe('tierlist')
  expect(tabOf('/mypage/data')).toBe('mypage')
  expect(tabOf('/augments')).toBeNull()
  expect(tabOf('/tierlistx')).toBeNull()
})

test('draftMayLeaveTo: 드래프트 사이·저장 뒤 빌드 상세만 확인 없이', () => {
  expect(draftMayLeaveTo({ pathname: '/en/draft/items', search: {} })).toBe(true)
  expect(draftMayLeaveTo({ pathname: '/build', search: { id: 'x', saved: 1 } })).toBe(true)
  expect(draftMayLeaveTo({ pathname: '/build', search: { id: 'x' } })).toBe(false)
  expect(draftMayLeaveTo({ pathname: '/home', search: {} })).toBe(false)
  expect(draftMayLeaveTo({ pathname: '/', search: undefined })).toBe(false)
})
