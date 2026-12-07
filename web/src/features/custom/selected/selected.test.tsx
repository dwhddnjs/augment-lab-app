import { renderToString } from 'react-dom/server'
import { expect, test, vi } from 'vitest'
import { CustomDraft } from '../../../core/custom/draft.ts'
import { loadGameData } from '../../../core/data/load.ts'
import { SelectedPanel } from './SelectedPanel.tsx'

vi.mock('../../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))

test('SelectedPanel: 개수·빈 칸 안내·지금 칸만 강조, 담으면 행과 제거 배지', async () => {
  const data = await loadGameData('ko')
  const draft = new CustomDraft(data, 'Ahri')
  const empty = renderToString(<SelectedPanel draft={draft} dropping={false} onChange={() => {}} />)
  expect(empty).toContain('카드를 넣어주세요')
  expect(empty).toContain('아이템을 넣어주세요')
  expect(empty).toContain('0/6')
  // 증강 칸 머리는 지금 칸이라 눌리지 않는다, 아이템 칸 머리는 전환 버튼
  expect(empty).toMatch(/<button type="button"[^>]*disabled=""[^>]*aria-label="증강 0\/6"/)
  expect(empty).toContain('aria-label="아이템 0/6 — 아이템 목록 보기"')

  draft.add(draft.list[0]!)
  const one = renderToString(<SelectedPanel draft={draft} dropping onChange={() => {}} />)
  expect(one).toContain('1/6')
  expect(one).toContain(draft.list[0]!.name)
  expect(one).toContain('aria-label="제거"')
})
