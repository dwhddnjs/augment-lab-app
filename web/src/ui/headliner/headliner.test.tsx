import { readFileSync } from 'node:fs'
import { renderToString } from 'react-dom/server'
import { beforeAll, expect, test, vi } from 'vitest'
import { loadGameData } from '../../core/data/load.ts'
import { DRAFT_EVENT_IDS, HEADLINER_IDS, STICKER_IDS } from '../../core/headliners/rules.ts'
import { HEADLINER_LOGOS, LINEUP, logoBoxHeight, logoInkLeft, stickerPortrait } from './assets.ts'
import { DetailCardRow } from './DetailCardRow.tsx'
import { HeadlinerLogo } from './HeadlinerLogo.tsx'
import { HeadlinerSummary } from './HeadlinerSummary.tsx'
import { MarkedText, skillMarkColor, statMarkColor } from './MarkedText.tsx'
import { SkillIcon } from './SkillIcon.tsx'

vi.mock('../../app/nav.tsx', () => ({ useLocale: () => 'ko' }))
beforeAll(() => loadGameData('ko'))

const res = new URL('../../../../native/android/app/src/main/res/drawable-nodpi/', import.meta.url)
/** PNG IHDR의 폭·높이 */
const pngSize = (url: string) => {
  const b = readFileSync(new URL(url.replace('/img/', ''), res))
  return [b.readUInt32BE(16), b.readUInt32BE(20)]
}

test('로고·초상 파일이 Android 에셋에 있고 px 표가 파일과 같다', () => {
  for (const id of HEADLINER_IDS) {
    const art = HEADLINER_LOGOS[id]
    expect(pngSize(art.small ?? art.src), id).toEqual(art.px)
    if (art.light) pngSize(art.light)
  }
  for (const id of STICKER_IDS) expect(pngSize(stickerPortrait(id))).toEqual([256, 128])
})

test('잉크 상자 높이·왼쪽 여백 (앱과 같은 식)', () => {
  expect(logoBoxHeight('kda', 28)).toBe(19) // 가로 워드마크는 절반 / ink 0.73
  expect(logoBoxHeight('bees', 28)).toBe(35)
  expect(logoBoxHeight('arcade', 28)).toBe(28)
  expect(logoInkLeft('kda', 19)).toBeCloseTo(19 * (1000 / 267) * 0.05)
  expect(logoInkLeft('bees', 35)).toBeCloseTo(3.5)
  expect(logoInkLeft('debonair', 28)).toBeCloseTo((28 - (28 * 377) / 470) / 2)
})

test('로고: 판은 0.12 여백, plain은 aspect 폭·흰 로고 칠·라이트 전용 그림', () => {
  const plate = renderToString(<HeadlinerLogo id="disco" size={40} />)
  expect(plate).toContain('--logo:url(/img/headliners_disco.png);width:40px;height:40px;padding:4.8')
  const kda = renderToString(<HeadlinerLogo id="kda" size={19} plain />)
  expect(kda).toContain('headliners_kda_mark.png')
  expect(kda).toMatch(/width:71\.1\d+px;height:19px/)
  const white = renderToString(<HeadlinerLogo id="disco" size={28} plain />)
  const notWhite = renderToString(<HeadlinerLogo id="heartsteel" size={28} plain />)
  expect(white.match(/class="([^"]*)"/)![1]!.split(' ')).toHaveLength(2)
  expect(notWhite.match(/class="([^"]*)"/)![1]!.split(' ')).toHaveLength(1)
  expect(renderToString(<HeadlinerLogo id="command-line" size={28} plain />)).toContain('--logo-light:url(/img/headliners_command_line_light.png)')
  expect(renderToString(<HeadlinerLogo id="command-line" size={28} />)).not.toContain('--logo-light')
})

test('스킬 아이콘: 이미지 없어도 키 배지(0.42·글자 0.6)', () => {
  const html = renderToString(<SkillIcon skill="q" size={40} />)
  expect(html).not.toContain('<img')
  expect(html).toContain('width:17px;height:17px;font-size:10px')
  expect(html).toContain('>Q</span>')
  expect(renderToString(<SkillIcon skill="r" size={40} spell={{ name: '달빛', image: 'X.png' }} />)).toContain('img/spell/X.png')
})

test('마크 텍스트: 아는 표시만 색, 나머지는 평문', () => {
  const html = renderToString(
    <p>
      <MarkedText text="[s]혼돈[/s] [e]강화[/e]! [x]색 없음[/x] [ad]공격력[/ad]" colors={(m) => skillMarkColor(m) ?? statMarkColor(m)} />
    </p>,
  )
  expect(html).toContain('<span style="color:var(--skill-spell)">혼돈</span>')
  expect(html).toContain('<span style="color:var(--skill-empower)">강화</span>')
  expect(html).toContain('색 없음')
  expect(html).not.toContain('[x]')
  expect(html).toContain('<span style="color:var(--stat-ad)">공격력</span>')
})

test('DetailCardRow: 강조색 변수, 설명 없으면 문단 없음', () => {
  const html = renderToString(<DetailCardRow accentColor="var(--rarity-gold)" title="제목" icon={<i />} compact />)
  expect(html).toContain('--row-accent:var(--rarity-gold)')
  expect(html).toContain('제목')
  expect(html).not.toContain('<p')
})

test('HeadlinerSummary: 펜타킬 스킬·하트스틸 스티커(모루 개수), 모르는 id는 비움', () => {
  expect(renderToString(<HeadlinerSummary headliner={{ id: 'nope', skills: [], stickers: [] }} />)).toBe('')
  expect(renderToString(<HeadlinerSummary />)).toBe('')
  const penta = renderToString(<HeadlinerSummary headliner={{ id: 'pentakill', skills: ['q', 'r'], stickers: [] }} championId="Aphelios" />)
  expect(penta).toContain('헤드라이너')
  expect(penta).toContain('--row-accent:var(--accent)')
  expect(penta.match(/--row-accent:var\(--rarity-gold\)/g)).toHaveLength(2)
  expect(penta).toContain('>Q</span>')
  const heart = renderToString(<HeadlinerSummary headliner={{ id: 'heartsteel', skills: [], stickers: ['aphelios', 'aphelios', 'sett', 'mystery'] }} compact />)
  expect(heart).toContain('×2')
  expect(heart).toContain('headliners_sticker_sett.png')
  expect(heart).toContain('220000_statanvil.png')
  expect(heart).toContain('능력치 모루 4개')
  expect(heart).not.toMatch(/\[\w+\]/) // 스티커 설명은 표시를 걷어낸다
})

test('LINEUP: 드래프트 이벤트 헤드라이너가 앞, 나머지가 뒤, 빠짐·중복 없음', () => {
  expect(LINEUP.slice(0, DRAFT_EVENT_IDS.length)).toEqual(HEADLINER_IDS.filter((id) => DRAFT_EVENT_IDS.includes(id)))
  expect(new Set(LINEUP).size).toBe(HEADLINER_IDS.length)
  expect(LINEUP.slice(DRAFT_EVENT_IDS.length).some((id) => DRAFT_EVENT_IDS.includes(id))).toBe(false)
})
