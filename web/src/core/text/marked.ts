// 헤드라이너 색 표기 "[s]스킬[/s] [e]강화[/e]!" (spec data.md §4.2, RN headliners/marked.ts).
// 같은 키로 열고 닫은 구간, 중첩 없음. 짝이 안 맞는 표기는 대괄호가 든 평문으로 남는다.
// 키 — 스티커: k·ad·ap·as·hp·sv(StatTextColors), 스킬 문구: e·s·h·b(SkillCardColors)
const MARK_RE = /\[(\w+)\](.*?)\[\/\1\]/g

export interface MarkedPart {
  text: string
  mark?: string
}

export function parseMarked(text: string): MarkedPart[] {
  const parts: MarkedPart[] = []
  let last = 0
  for (const m of text.matchAll(MARK_RE)) {
    if (m.index > last) parts.push({ text: text.slice(last, m.index) })
    parts.push({ text: m[2]!, mark: m[1]! })
    last = m.index + m[0].length
  }
  if (last < text.length) parts.push({ text: text.slice(last) })
  return parts
}

/** 표기를 걷어낸 평문 */
export const stripMarks = (text: string): string =>
  parseMarked(text)
    .map((p) => p.text)
    .join('')
