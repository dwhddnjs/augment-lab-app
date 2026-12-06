import { renderToString } from 'react-dom/server'
import { beforeAll, expect, test, vi } from 'vitest'
import { gameData, loadGameData } from '../../../core/data/load.ts'
import { AramCard } from './AramCard.tsx'
import { cardBadgeFor } from './CardMarks.tsx'
import { SkillCard } from './SkillCard.tsx'

vi.mock('../../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
beforeAll(() => loadGameData('ko'))

const noop = () => {}

test('표식: K/DA·열혈 팬은 4라운드 뒤 보너스만, 그 밖엔 슬롯 스티커', () => {
  expect(cardBadgeFor('kda', 3, null)).toBeUndefined()
  expect(cardBadgeFor('kda', 4, null)).toBe('kda')
  expect(cardBadgeFor('worlds', 4, 'sett')).toBe('worlds')
  expect(cardBadgeFor('heartsteel', 2, 'sett')).toEqual({ sticker: 'sett' })
  expect(cardBadgeFor('pentakill', 4, null)).toBeUndefined()
})

test('AramCard: 전환 이름, 스티커 얼굴·효과 줄, 빈 효과 줄은 자리만, 리롤 사용 후 잠김', () => {
  const aug = gameData('ko').augmentPool[0]!
  const html = renderToString(
    <AramCard
      augment={{ ...aug, transmuted: true }}
      cardWidth={110}
      rerolled
      hacked={false}
      disabled={false}
      badge={{ sticker: 'sett' }}
      stickerLine={{ sticker: 'sett' }}
      onPick={noop}
      onReroll={noop}
    />,
  )
  expect(html).toContain(`전환: ${aug.name}`)
  expect(html).toContain('headliners_sticker_sett.png')
  expect(html).toContain(gameData('ko').headliners.stickers.sett!.name)
  expect(html).toMatch(/aria-label="리롤" disabled=""/)

  const empty = renderToString(
    <AramCard augment={aug} cardWidth={110} rerolled={false} hacked disabled={false} stickerLine={{ sticker: null }} onPick={noop} onReroll={noop} />,
  )
  expect(empty).toContain('width:110px;height:13px') // ko 한 줄 13 자리
  expect(empty).toContain('headliners_command_line_reroll')
})

test('SkillCard: 스킬 이름·키·스펠 이름 치환, 챔피언 얼굴, 펜타킬 로고, 골드 그림자', () => {
  const data = gameData('ko')
  const champ = data.champions.find((c) => data.championSpells[c.id])!
  const html = renderToString(<SkillCard skill="q" championId={champ.id} cardWidth={110} disabled={false} onPick={noop} />)
  expect(html).toContain('[Q]')
  expect(html).toContain(data.championSpells[champ.id]!.q.name)
  expect(html).not.toContain('{spell}')
  expect(html).toContain(champ.imageKey)
  expect(html).toContain('headliners_pentakill.png')
  expect(html).toContain('url(/img/augment_card_frame_gold.png)')
})
