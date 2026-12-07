// 카드 선택·리롤 연출 상태 (RN use-card-pick-anim.ts, iOS CardPickAnim). spec design-system.md §3.5.
// - pick: 고른 카드 바운스 + 나머지 퇴장 → 380ms 뒤 commit
// - reroll: 대상 카드 퇴장 → 220ms 뒤 swap(그 슬롯만 fade로 재등장)
// 화면은 카드 key를 `${roundKey}-${카드 id}`로 잡는다 — 라운드가 바뀌면 카드를 새로 만들어 flip으로 맞는다.
import { useEffect, useRef, useState } from 'react'

/** 고른 카드는 튀고(picked), 나머지는 사라지고(unchosen), 리롤 대상은 흐려진다(reroll) */
export type CardExitMode = 'none' | 'picked' | 'unchosen' | 'reroll'
/** 새 라운드는 flip, 리롤 교체분은 fade */
export type CardEntryMode = 'flip' | 'fade'

export const PICK_DELAY_MS = 380
export const REROLL_DELAY_MS = 220
/** flip 등장: 카드마다 index×90 늦게, 회전 380ms — 회전이 끝나기 전엔 고를 수 없다 */
export const FLIP_STAGGER_MS = 90
export const FLIP_MS = 380

type AnimState = { exit: CardExitMode[]; entry: CardEntryMode[]; animating: boolean; roundKey: number }

const fresh = (count: number, roundKey: number): AnimState => ({
  exit: Array(count).fill('none'),
  entry: Array(count).fill('flip'),
  animating: false,
  roundKey,
})

export function useCardPickAnim(count: number) {
  const [state, setState] = useState(() => fresh(count, 0))
  /** 재진입 차단 — 두 손가락·두 키를 동시에 눌러도 하나만 통과한다 */
  const busy = useRef(false)
  const timer = useRef<ReturnType<typeof setTimeout>>(undefined)
  /** 이번 라운드 flip이 시작된 시각(카드가 마운트된 때) */
  const enteredAt = useRef(0)
  // 떠난 화면에서 commit이 돌면 아이템 화면이 뒤늦게 다시 열린다
  useEffect(() => () => clearTimeout(timer.current), [])

  return {
    ...state,
    /** 카드가 처음 마운트될 때(등장 연출이 끝난 뒤) 부른다 */
    enter: () => {
      enteredAt.current = performance.now()
    },
    /** 펼쳐지는 중인 카드는 고를 수 없다 — 연출을 건너뛰려는 연타가 다음 카드를 집어 버린다 */
    settled: (i: number) => state.entry[i] === 'fade' || performance.now() >= enteredAt.current + i * FLIP_STAGGER_MS + FLIP_MS,
    /** 선택. commit이 true(화면을 떠남)면 고른 모습 그대로 멈추고 busy도 풀지 않는다 */
    pick(i: number, commit: () => boolean) {
      if (busy.current) return
      busy.current = true
      setState((s) => ({ ...s, animating: true, exit: s.exit.map((_, j) => (j === i ? 'picked' : 'unchosen')) }))
      timer.current = setTimeout(() => {
        if (commit()) return
        busy.current = false
        enteredAt.current = performance.now()
        setState((s) => fresh(count, s.roundKey + 1))
      }, PICK_DELAY_MS)
    },
    /** 리롤 — 대상 슬롯만 교체하고, 그 슬롯은 flip 대신 fade로 돌아온다 */
    reroll(i: number, swap: () => void) {
      if (busy.current) return
      busy.current = true
      setState((s) => ({ ...s, animating: true, exit: s.exit.map((_, j) => (j === i ? 'reroll' : 'none')) }))
      timer.current = setTimeout(() => {
        busy.current = false
        swap()
        setState((s) => ({ ...s, animating: false, exit: Array(count).fill('none'), entry: s.entry.with(i, 'fade') }))
      }, REROLL_DELAY_MS)
    },
  }
}
