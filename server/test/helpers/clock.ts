import { Clock } from '../../src/common/clock'

/** 멈춰 있는 시계 — advance()로만 간다 */
export class FakeClock extends Clock {
  constructor(private t = Date.parse('2026-12-09T00:00:00Z')) {
    super()
  }

  override now() {
    return new Date(this.t)
  }

  advance(ms: number) {
    this.t += ms
  }
}
