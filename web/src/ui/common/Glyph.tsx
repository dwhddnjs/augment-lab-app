// iOS 시스템 기호를 Android(ui/design/Glyphs.kt)와 같은 외곽·선 굵기의 SVG로 — MCI 글리프는 굵기·비율이 달라 픽셀이 안 맞는다.
// 크기는 기호의 보이는 외곽(선 두께 포함). 색은 currentColor. 장식이라 스크린리더에서 뺀다.
import type { ReactNode } from 'react'

type Spec = { w: number; h: number; stroke: number }

/** "전체 보기 ›" chevron — 12 칸 안 잉크 6.3×11.6 */
export const LINK_CHEVRON: Spec = { w: 6.3, h: 11.6, stroke: 1.35 }
/** 설정 행 끝 chevron.right 13pt */
export const ROW_CHEVRON: Spec = { w: 6.3, h: 11, stroke: 1.6 }
/** 검색 돋보기 magnifyingglass */
const SEARCH: Spec = { w: 16, h: 16.3, stroke: 2 }

function Svg({ spec, className, children }: { spec: Spec; className?: string; children: ReactNode }) {
  return (
    <svg
      aria-hidden
      className={className}
      width={spec.w}
      height={spec.h}
      viewBox={`0 0 ${spec.w} ${spec.h}`}
      fill="none"
      stroke="currentColor"
      strokeWidth={spec.stroke}
      strokeLinecap="round"
      strokeLinejoin="round"
      style={{ flex: 'none', display: 'block' }}
    >
      {children}
    </svg>
  )
}

export function ChevronGlyph({ spec, className }: { spec: Spec; className?: string }) {
  const { w, h, stroke } = spec
  const e = stroke / 2
  return (
    <Svg spec={spec} className={className}>
      <path d={`M${e} ${e}L${w - e} ${h / 2}L${e} ${h - e}`} />
    </Svg>
  )
}

export function SearchGlyph({ className }: { className?: string }) {
  const { w, h, stroke } = SEARCH
  const e = stroke / 2
  const r = w * 0.39 - e
  return (
    <Svg spec={SEARCH} className={className}>
      <circle cx={e + r} cy={e + r} r={r} />
      <path d={`M${w * 0.67} ${h * 0.67}L${w - e} ${h - e}`} />
    </Svg>
  )
}
