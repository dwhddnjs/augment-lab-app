// __root의 validateSearch. 모르는 값은 버린다(딥링크 방어). 헤드라이너 id 검증은 쓰는 쪽(챔피언 선택·드래프트)이 한다.
export type LaunchMode = 'mode' | 'aram' | 'custom'
export type LaunchSearch = { launch?: LaunchMode; headliner?: string }

const MODES: readonly string[] = ['mode', 'aram', 'custom']

export function parseLaunchSearch(raw: Record<string, unknown>): LaunchSearch {
  const out: LaunchSearch = {}
  if (typeof raw.launch === 'string' && MODES.includes(raw.launch)) out.launch = raw.launch as LaunchMode
  if (typeof raw.headliner === 'string' && raw.headliner) out.headliner = raw.headliner
  return out
}
