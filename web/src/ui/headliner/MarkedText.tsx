// "[s]스킬[/s] [e]강화[/e]!" → 표시한 구간만 colors(표시) 색을 입힌 글 (RN aram/components/marked-text.tsx, 앱 markedText).
// 표시 밖(과 색이 없는 표시)은 감싼 요소의 색을 따른다. 조각만 내놓아 앞뒤 글과 한 줄로 이어진다.
//   펜타킬 스킬 카드: <MarkedText text={s} colors={skillMarkColor} />
//   HEARTSTEEL 스티커 문구: <MarkedText text={s} colors={statMarkColor} /> — 카드가 data-theme="dark"라 다크 색이 된다
import { parseMarked } from '../../core/text/marked.ts'

const SKILL_MARKS: Record<string, string> = {
  e: 'var(--skill-empower)',
  s: 'var(--skill-spell)',
  h: 'var(--skill-heal)',
  b: 'var(--skill-shield)',
}
const STAT_MARKS = ['k', 'ad', 'ap', 'as', 'hp', 'sv']

/** 스킬 문구 e·s·h·b → SkillCardColors */
export const skillMarkColor = (mark: string): string | undefined => SKILL_MARKS[mark]
/** 스티커 k·ad·ap·as·hp·sv → StatTextColors(모드는 data-theme가 정한다) */
export const statMarkColor = (mark: string): string | undefined => (STAT_MARKS.includes(mark) ? `var(--stat-${mark})` : undefined)

export function MarkedText({ text, colors }: { text: string; colors: (mark: string) => string | undefined }) {
  return parseMarked(text).map((part, i) => {
    const color = part.mark && colors(part.mark)
    return color ? (
      <span key={i} style={{ color }}>
        {part.text}
      </span>
    ) : (
      part.text
    )
  })
}
