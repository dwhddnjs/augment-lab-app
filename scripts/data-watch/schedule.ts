/**
 * 오늘이 데이터 수집일인가 (spec data-release.md §4.1). 패치일 D(라이엇 표, 미국 서부 날짜) +1·+2·+7일.
 * 일정표가 끝났으면(다음 해 미공개) 매주 목요일. 날짜는 KST — 크론은 04:17 UTC = 13:17 KST.
 *
 * Run: node scripts/data-watch/schedule.ts  → GITHUB_OUTPUT 형식(run=·reason=·schedule_update=)
 *      FORCE=true 면 run=true
 */
import fs from 'node:fs';

export type Schedule = { source: string; patches: { patch: string; date: string }[] };

const DAY = 86_400_000;
const OFFSETS = [1, 2, 7];

/** 'YYYY-MM-DD' + n일 */
export const addDays = (date: string, n: number) => new Date(Date.parse(`${date}T00:00:00Z`) + n * DAY).toISOString().slice(0, 10);

/** 지금 시각의 KST 날짜 */
export const kstToday = (now = new Date()) => new Date(now.getTime() + 9 * 3_600_000).toISOString().slice(0, 10);

const lastDate = (s: Schedule) => s.patches.map((p) => p.date).sort().at(-1) ?? '0000-00-00';

export function isRunDay(today: string, s: Schedule): { run: boolean; reason: string } {
  for (const p of s.patches)
    for (const n of OFFSETS) if (addDays(p.date, n) === today) return { run: true, reason: `${p.patch} D+${n}` };
  if (lastDate(s) < today && new Date(`${today}T00:00:00Z`).getUTCDay() === 4)
    return { run: true, reason: '일정표 밖 — 매주 목요일' };
  return { run: false, reason: '수집일 아님' };
}

/** 마지막 패치일이 지났거나 30일 안 → 다음 해 일정표를 넣을 때 */
export const needsScheduleUpdate = (today: string, s: Schedule) => lastDate(s) <= addDays(today, 30);

if (import.meta.main) {
  const s: Schedule = JSON.parse(fs.readFileSync(new URL('patch-schedule.json', import.meta.url), 'utf8'));
  const today = kstToday();
  const day = process.env.FORCE === 'true' ? { run: true, reason: '수동 실행(force)' } : isRunDay(today, s);
  console.log(`run=${day.run}\nreason=${today} ${day.reason}\nschedule_update=${needsScheduleUpdate(today, s)}`);
}
