import assert from 'node:assert/strict';
import { test } from 'node:test';
import schedule from './patch-schedule.json' with { type: 'json' };
import { addDays, isRunDay, kstToday, needsScheduleUpdate, type Schedule } from './schedule.ts';

const s = schedule as Schedule;
const run = (today: string, sch = s) => isRunDay(today, sch);

test('일정표 — 2026년 24개, 날짜 순, 겹침 없음', () => {
  assert.equal(s.patches.length, 24);
  assert.equal(s.patches[0]!.patch, '26.01');
  assert.equal(s.patches.at(-1)!.patch, '26.24');
  const dates = s.patches.map((p) => p.date);
  assert.deepEqual([...dates].sort(), dates);
  assert.equal(new Set(dates).size, 24);
});

test('패치일 D+1·D+2·D+7만 수집일', () => {
  assert.deepEqual(run('2026-11-19'), { run: true, reason: '26.23 D+1' });
  assert.deepEqual(run('2026-11-20'), { run: true, reason: '26.23 D+2' });
  assert.deepEqual(run('2026-11-25'), { run: true, reason: '26.23 D+7' });
  for (const d of ['2026-11-18', '2026-11-21', '2026-11-24', '2026-11-26']) assert.equal(run(d).run, false, d);
});

test('월말·연말 넘김', () => {
  const sch: Schedule = { source: '', patches: [{ patch: 'x', date: '2026-01-30' }, { patch: 'y', date: '2026-12-30' }] };
  assert.equal(run('2026-02-01', sch).reason, 'x D+2');
  assert.equal(run('2026-12-31', sch).reason, 'y D+1');
  assert.equal(run('2027-01-06', sch).reason, 'y D+7');
  assert.equal(addDays('2028-02-28', 1), '2028-02-29');
});

test('26.24 뒤(일정표 밖)는 목요일만', () => {
  assert.equal(run('2026-12-16').reason, '26.24 D+7');
  assert.deepEqual(run('2026-12-17'), { run: true, reason: '일정표 밖 — 매주 목요일' });
  assert.equal(run('2026-12-18').run, false);
  assert.equal(run('2027-01-07').run, true);
  // 일정 안의 목요일은 수집일이 아니다
  assert.equal(run('2026-11-26').run, false);
});

test('일정표 갱신 알림 — 마지막 날짜가 30일 안이거나 지났을 때', () => {
  assert.equal(needsScheduleUpdate('2026-11-08', s), false);
  assert.equal(needsScheduleUpdate('2026-11-09', s), true);
  assert.equal(needsScheduleUpdate('2027-03-01', s), true);
});

test('KST 날짜 — 04:17 UTC는 같은 날, 15:00 UTC는 다음 날', () => {
  assert.equal(kstToday(new Date('2026-12-10T04:17:00Z')), '2026-12-10');
  assert.equal(kstToday(new Date('2026-12-10T15:00:00Z')), '2026-12-11');
});
