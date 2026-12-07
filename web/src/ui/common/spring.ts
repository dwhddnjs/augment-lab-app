// 앱 스프링(Reanimated withSpring·SwiftUI interpolatingSpring)을 CSS linear() 이징으로 — 0→1을 그대로 적분해 점을 찍는다.
// 쓰는 쪽: `transition: transform var(--x-ms) var(--x-ease)` + style에 { '--x-ms': `${ms}ms`, '--x-ease': easing }.

export type Spring = { stiffness: number; damping: number; mass?: number }

/** [eps]: 목표까지 남은 거리(0~1)·속도가 이보다 작아지면 끝. 넘침은 그대로(서랍은 과감쇠라 원래 안 넘친다) */
export function springEasing({ stiffness, damping, mass = 1 }: Spring, eps = 0.005, points = 40): { easing: string; ms: number } {
  const dt = 1 / 1000
  const xs: number[] = []
  let x = 0
  let v = 0
  for (let t = 0; t < 10; t += dt) {
    xs.push(x)
    if (t > 0 && Math.abs(1 - x) < eps && Math.abs(v) < eps * 10) break
    v += ((stiffness * (1 - x) - damping * v) / mass) * dt
    x += v * dt
  }
  const n = xs.length - 1
  const stops = Array.from({ length: points + 1 }, (_, i) => {
    const y = i === points ? 1 : (xs[Math.round((i / points) * n)] ?? 1)
    return `${+y.toFixed(4)} ${+((i / points) * 100).toFixed(2)}%`
  })
  return { easing: `linear(${stops.join(', ')})`, ms: n }
}

/** 서랍(react-native-drawer-layout 기본, spec §3.10): stiffness 1000 · damping 500 · mass 3 — 과감쇠, 동작 줄이기 무시 */
export const DRAWER_SPRING = springEasing({ stiffness: 1000, damping: 500, mass: 3 })

/** iOS 26 세그먼트 선택 칸(Android IosSegmented: dampingRatio 0.85 · stiffness 400) */
export const SEGMENT_SPRING = springEasing({ stiffness: 400, damping: 2 * 0.85 * Math.sqrt(400) })
