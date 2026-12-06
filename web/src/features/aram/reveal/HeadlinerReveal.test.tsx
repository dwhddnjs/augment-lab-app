import { renderToString } from 'react-dom/server'
import { beforeAll, expect, test, vi } from 'vitest'
import { loadGameData } from '../../../core/data/load.ts'
import { HEADLINER_IDS } from '../../../core/headliners/rules.ts'
import { HeadlinerReveal } from './HeadlinerReveal.tsx'

vi.mock('../../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
beforeAll(() => loadGameData('ko'))

test('헤드라이너 13종 모두 이름·설명·조명색을 그린다', async () => {
  const { headliners } = (await loadGameData('ko')).headliners
  for (const id of HEADLINER_IDS) {
    const html = renderToString(<HeadlinerReveal headliner={id} onDone={() => {}} />)
    expect(html, id).toContain('이번 무대의 헤드라이너')
    expect(html, id).toContain(headliners[id]!.name)
    expect(html, id).toContain(`var(--headliner-${id})`)
    expect(html, id).toContain('data-theme="dark"')
  }
})

test('모르는 id는 그리지 않는다', () => {
  expect(renderToString(<HeadlinerReveal headliner="nope" onDone={() => {}} />)).toBe('')
})
