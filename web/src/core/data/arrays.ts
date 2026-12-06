// 배열 순수 유틸 (RN src/lib/arrays.ts) — 뽑기와 id 해석

/**
 * pool에서 서로 다른 count개를 뽑는다. used에 든 id는 건너뛰고, 뽑은 id를 used에 넣는다(이어 뽑기용).
 * 풀이 모자라면 뽑히는 만큼만 돌려준다.
 */
export function sampleDistinct<T extends { id: string }>(
  pool: readonly T[],
  count: number,
  used: Set<string>,
  random: () => number = Math.random,
): T[] {
  const available = pool.filter((a) => !used.has(a.id))
  const result: T[] = []
  while (result.length < count && available.length > 0) {
    const [chosen] = available.splice(Math.floor(random() * available.length), 1) as [T]
    result.push(chosen)
    used.add(chosen.id)
  }
  return result
}

/** id 목록을 실제 객체로. 데이터 갱신으로 사라진 id는 조용히 버린다 — 저장된 빌드가 죽으면 안 된다 */
export const resolveIds = <T>(ids: readonly string[] | undefined, table: ReadonlyMap<string, T>): T[] =>
  (ids ?? []).flatMap((id) => {
    const x = table.get(id)
    return x === undefined ? [] : [x]
  })
