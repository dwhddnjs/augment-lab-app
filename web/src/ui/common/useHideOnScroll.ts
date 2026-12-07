import { useEffect, useState } from 'react'

/** 맨 위 근처에선 늘 보인다 — 상단 바 높이쯤 */
const TOP_ZONE = 80
/** 이만큼 넘게 움직여야 방향으로 본다(트랙패드 떨림·관성 끝 무시) */
const JITTER = 6

/** 아래로 스크롤하면 true(숨김), 위로 스크롤하거나 맨 위 근처면 false — 데스크톱 상단 바·랜딩 모바일 머리에 쓴다. enabled가 false면 늘 false */
export function useHideOnScroll(enabled = true): boolean {
  const [hidden, setHidden] = useState(false)
  useEffect(() => {
    if (!enabled) return setHidden(false)
    let last = window.scrollY
    const onScroll = () => {
      const y = window.scrollY
      if (y < TOP_ZONE) setHidden(false)
      else if (Math.abs(y - last) < JITTER) return
      else setHidden(y > last)
      last = y
    }
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [enabled])
  return hidden
}
