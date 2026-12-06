// 증강 설명 정리 (spec data.md §4.1, RN src/lib/augment-text.ts) — 이 순서 그대로.
//  - EN(위키): 파이프 마크업("power|ap"), ";color", "{{ template }}"
//  - KO(게임 문자열표): 리치 태그(<scaleAD>…), "%i:icon%", "@var@" 숫자 자리표시자
export function cleanAugmentDescription(raw: string): string {
  return raw
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<[^>]+>/g, '')
    .replace(/\(%i:[^%]*%\)/g, '')
    .replace(/%i:[^%]*%/g, '')
    .replace(/@[^@]+@%?/g, '')
    .replace(/\{\{[^}]*\}\}/g, '')
    .replace(/\|[a-zA-Z]+/g, '')
    .replace(/;[^|<\s]+/g, '')
    .replace(/\(\s*\)/g, '')
    .replace(/\s+([.,%)])/g, '$1')
    .replace(/[ \t]{2,}/g, ' ')
    .replace(/\n{2,}/g, '\n')
    .trim()
}

/** 치환자({n}·{spell}·{patch}·{date})를 바꾼다. String.replace라 처음 한 번만 바뀐다(앱 동작 그대로, §4.3) */
export const fillFirst = (template: string, token: string, value: string): string =>
  template.replace(token, () => value)
