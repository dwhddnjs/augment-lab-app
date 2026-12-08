// 지금 시각 — 테스트는 FakeClock(test/helpers)으로 바꿔 끼운다. 만료·연장 계산은 Date.now() 대신 이것만
import { Injectable } from '@nestjs/common'

@Injectable()
export class Clock {
  now(): Date {
    return new Date()
  }
}
