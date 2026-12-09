import assert from 'node:assert/strict';
import { test } from 'node:test';
import { detect, SOURCES } from './detect.ts';

const fake = (over: Partial<Record<keyof typeof SOURCES, string>> = {}) => {
  const body: Record<string, string> = {
    [SOURCES.versions]: over.versions ?? '["16.24.1","16.23.1"]',
    [SOURCES.augmentLists]: over.augmentLists ?? '{"KIWI":[1,2]}',
    [SOURCES.cherryAugments]: over.cherryAugments ?? '[{"id":1}]',
  };
  return async (url: string) => {
    if (!(url in body)) throw new Error(`예상 밖 ${url}`);
    return body[url]!;
  };
};

test('새 DDragon 버전·처음 보는 증강 목록 → 셋 다', async () => {
  const r = await detect(fake(), { ddragonVersion: '16.23.1' }, {});
  assert.deepEqual(r.steps, ['ddragon', 'augments', 'tierlist']);
  assert.equal(r.latest, '16.24.1');
  assert.match(r.augmentsHash, /^[0-9a-f]{64}$/);
});

test('같은 버전·같은 해시 → 티어리스트만', async () => {
  const { augmentsHash } = await detect(fake(), { ddragonVersion: '16.24.1' }, {});
  const r = await detect(fake(), { ddragonVersion: '16.24.1' }, { augmentsHash });
  assert.deepEqual(r.steps, ['tierlist']);
});

test('증강 목록 어느 쪽이 바뀌어도 해시가 바뀐다', async () => {
  const base = (await detect(fake(), { ddragonVersion: '16.24.1' }, {})).augmentsHash;
  for (const over of [{ augmentLists: '{"KIWI":[1,2,3]}' }, { cherryAugments: '[{"id":2}]' }]) {
    const r = await detect(fake(over), { ddragonVersion: '16.24.1' }, { augmentsHash: base });
    assert.deepEqual(r.steps, ['augments', 'tierlist']);
  }
});

test('네트워크 실패·빈 버전 목록은 던진다(크론이 실패로 끝나 메일)', async () => {
  await assert.rejects(detect(async () => { throw new Error('503'); }, { ddragonVersion: 'x' }, {}), /503/);
  await assert.rejects(detect(fake({ versions: '[]' }), { ddragonVersion: 'x' }, {}), /비어 있음/);
});
