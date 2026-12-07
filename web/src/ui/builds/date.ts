// 빌드 카드 날짜 표시 (RN builds/utils/date.ts, 앱 UI/Builds/BuildDate) — 오늘·어제는 말로, 그 밖은 "11.18"(다른 해면 "2025.11.18").
// 날짜 경계는 로컬 자정이다.
import type { Locale } from '../../core/data/locale.ts'
import { L10n } from '../../core/settings/l10n.ts'

const L = L10n({ ko: { today: '오늘', yesterday: '어제' }, en: { today: 'Today', yesterday: 'Yesterday' } })

const DAY_MS = 24 * 60 * 60 * 1000

/** 로컬 자정 기준 며칠 전인지. DST로 하루가 23·25시간인 날이 있어 반올림한다 */
function daysAgo(date: Date, now: Date): number {
  const midnight = (d: Date) => new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime()
  return Math.round((midnight(now) - midnight(date)) / DAY_MS)
}

/** createdAt(ISO 8601, 밀리초 있거나 없거나) → 카드 날짜. 읽을 수 없으면 '' */
export function dayLabel(iso: string, locale: Locale, now = new Date()): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return ''
  const ago = daysAgo(date, now)
  if (ago === 0) return L.t(locale)('today')
  if (ago === 1) return L.t(locale)('yesterday')
  const md = `${date.getMonth() + 1}.${date.getDate()}`
  return date.getFullYear() === now.getFullYear() ? md : `${date.getFullYear()}.${md}`
}

/** 최근 7일(오늘 포함) 안에 만든 빌드인지 — 홈 필터 "최근 7일" */
export function isWithinWeek(iso: string, now = new Date()): boolean {
  const date = new Date(iso)
  return !Number.isNaN(date.getTime()) && daysAgo(date, now) < 7
}
