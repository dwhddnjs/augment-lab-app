// 아이콘 — Android(ui/design/Icon.kt)와 같은 MCI·MI 폰트 글리프를 코드포인트로 그린다. 모양이 앱과 같다.
// 글리프맵 전체(MCI 217KB)를 번들에 넣지 않으려고 앱이 쓰는 이름만 표로 둔다. 값은 Icon.test.ts가 Android 글리프맵과 맞춰 본다.
// 새 이름이 필요하면 이 표에 한 줄 추가(glyphmaps/*.json에서 값 복사).
import type { CSSProperties } from 'react'

const MCI = {
  shield: 0xf0498,
  star: 0xf04ce,
  shimmer: 0xf1545,
  refresh: 0xf0450,
  snowflake: 0xf0717,
  'tune-variant': 0xf1542,
  close: 0xf0156,
  check: 0xf012c,
  'format-list-bulleted': 0xf0279,
  'cards-outline': 0xf0639,
  'trash-can-outline': 0xf0a7a,
  plus: 0xf0415,
  magnify: 0xf0349,
  'close-circle': 0xf0159,
  'close-circle-outline': 0xf015a,
  'arrow-down-circle-outline': 0xf0cdc,
  restart: 0xf0709,
  'view-grid': 0xf0570,
  'view-grid-outline': 0xf11d9,
  'hexagon-outline': 0xf02d9,
  'hexagon-slice-6': 0xf0ac8,
  'hexagon-multiple': 0xf06e1,
  sword: 0xf04e5,
  apps: 0xf003b,
  'shoe-sneaker': 0xf15c8,
  'chevron-right': 0xf0142,
  'arrow-left': 0xf004d,
  'circle-half-full': 0xf1396,
  web: 0xf059f,
  harddisk: 0xf02ca,
  'information-outline': 0xf02fd,
  'gamepad-variant-outline': 0xf0eb7,
  xml: 0xf05c0,
  'email-outline': 0xf01f0,
  'hand-back-left-outline': 0xf182c,
  'tray-arrow-up': 0xf011d,
  'tray-arrow-down': 0xf0120,
  logout: 0xf0343,
} as const

/** MaterialIcons — 탭바·`+`만 */
const MI = {
  home: 0xe88a,
  'bar-chart': 0xe26b,
  'account-circle': 0xe853,
  add: 0xe145,
} as const

export type MciName = keyof typeof MCI
export type MiName = keyof typeof MI

/** iOS SF Symbol → 글리프(android-mapping.md §3, Android core/design/IconNames.kt). 탭바 3개만 MI */
export const SF = {
  xmark: ['mci', 'close'],
  checkmark: ['mci', 'check'],
  'chevron.right': ['mci', 'chevron-right'],
  'chevron.left': ['mci', 'arrow-left'],
  'list.bullet': ['mci', 'format-list-bulleted'],
  'square.grid.2x2.fill': ['mci', 'view-grid'],
  'slider.horizontal.3': ['mci', 'tune-variant'],
  plus: ['mci', 'plus'],
  'circle.lefthalf.filled': ['mci', 'circle-half-full'],
  globe: ['mci', 'web'],
  externaldrive: ['mci', 'harddisk'],
  'info.circle': ['mci', 'information-outline'],
  gamecontroller: ['mci', 'gamepad-variant-outline'],
  'chevron.left.forwardslash.chevron.right': ['mci', 'xml'],
  envelope: ['mci', 'email-outline'],
  'hand.raised': ['mci', 'hand-back-left-outline'],
  'square.and.arrow.up': ['mci', 'tray-arrow-up'],
  'square.and.arrow.down': ['mci', 'tray-arrow-down'],
  trash: ['mci', 'trash-can-outline'],
  'rectangle.portrait.and.arrow.right': ['mci', 'logout'],
  house: ['mi', 'home'],
  'chart.bar': ['mi', 'bar-chart'],
  'person.crop.circle': ['mi', 'account-circle'],
} as const satisfies Record<string, readonly ['mci', MciName] | readonly ['mi', MiName]>

export type SfName = keyof typeof SF

/** MCI 글리프가 iOS 기호보다 클 때 배율(Android SfSymbols.scale) */
const SF_SCALE: Partial<Record<SfName, number>> = { 'hand.raised': 0.865 }

export type IconProps = ({ kind: 'mci'; name: MciName } | { kind: 'mi'; name: MiName } | { kind: 'sf'; name: SfName }) & {
  /** 아이콘 칸 크기(px = pt). 글자 크기 설정을 따르지 않는다 */
  size: number
  /** CSS 색(토큰 변수). 기본은 글자색을 물려받는다 */
  color?: string
  className?: string
}

/** 장식이다 — 스크린리더에서 뺀다. 뜻이 있는 버튼은 버튼에 aria-label을 준다. */
export function Icon(props: IconProps) {
  const { size, color, className } = props
  const [font, name] = props.kind === 'sf' ? SF[props.name] : [props.kind, props.name]
  const cp = font === 'mi' ? MI[name as MiName] : MCI[name as MciName]
  const scale = props.kind === 'sf' ? SF_SCALE[props.name] : undefined
  const style: CSSProperties = { width: size, height: size, fontSize: size, color, transform: scale ? `scale(${scale})` : undefined }
  return (
    <span aria-hidden className={`icon icon-${font}${className ? ` ${className}` : ''}`} style={style}>
      {String.fromCodePoint(cp)}
    </span>
  )
}

export const iconCodepoints = { mci: MCI, mi: MI }
