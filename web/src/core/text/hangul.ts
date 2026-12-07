// 이름 부분일치 + 한글 초성 검색 (spec data.md §5, RN src/lib/hangul.ts)
const CHOSEONG = 'ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ'

const toChoseong = (s: string): string =>
  Array.from(s, (ch) => {
    const c = ch.charCodeAt(0)
    return c >= 0xac00 && c <= 0xd7a3 ? CHOSEONG[Math.floor((c - 0xac00) / 588)]! : ch
  }).join('')

/** 챔피언·증강 등 이름 검색. 빈 질의는 전부 일치, 초성만으로 된 질의는 초성 문자열과 비교. "아ㅌ"처럼 섞이면 불일치 */
export function matchName(name: string, query: string): boolean {
  const q = query.trim().toLowerCase()
  if (!q) return true
  if (name.toLowerCase().includes(q)) return true
  return /^[ㄱ-ㅎ\s]+$/.test(q) && toChoseong(name).includes(q)
}
