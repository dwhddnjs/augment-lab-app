import { renderToString } from 'react-dom/server'
import { expect, test, vi } from 'vitest'
import { RerollButton } from './RerollButton.tsx'

vi.mock('../../app/nav.tsx', () => ({ useLocale: () => 'en' }))
const render = (p: { used?: boolean; hacked?: boolean; disabled?: boolean }) =>
  renderToString(<RerollButton used={false} hacked={false} disabled={false} onClick={() => {}} {...p} />)

test('보통: 라벨·refresh 18, 쓰거나 연출 중이면 잠김', () => {
  const html = render({})
  expect(html).toContain('aria-label="Reroll"')
  expect(html).toContain('width:18px')
  expect(html).not.toContain('disabled')
  expect(render({ used: true })).toContain('disabled')
  expect(render({ disabled: true })).toContain('disabled')
})

test('해킹: 다크·라이트·점멸 그림, 쓰면 보통 버튼으로', () => {
  const html = render({ hacked: true })
  for (const s of ['reroll.png', 'reroll_light.png', 'reroll_flash.png']) expect(html).toContain(`/img/headliners_command_line_${s}`)
  const used = render({ hacked: true, used: true })
  expect(used).not.toContain('<img')
  expect(used).toContain('disabled')
})
