import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ICON_BASE, withIconUrls } from './augment-icon-urls.ts';
import { patchFromVersion } from './patch.ts';

const aug = (id: string, extra = {}) => ({ id, name: id, iconPath: `/x/${id}_small.png`, ...extra, rarity: 'gold' });

test('data/img에 있으면 iconPath 바로 뒤에 iconUrl, 없어지면 뺀다', () => {
  const { augments, changed } = withIconUrls([aug('bees'), aug('adapt')], new Set(['bees.png']));
  assert.equal(changed, 1);
  assert.deepEqual(Object.keys(augments[0]!), ['id', 'name', 'iconPath', 'iconUrl', 'rarity']);
  assert.equal(augments[0]!.iconUrl, `${ICON_BASE}bees.png`);
  assert.equal(augments[1]!.iconUrl, undefined);

  const again = withIconUrls(augments, new Set(['bees.png']));
  assert.equal(again.changed, 0);
  const gone = withIconUrls(augments, new Set());
  assert.equal(gone.changed, 1);
  assert.deepEqual(Object.keys(gone.augments[0]!), ['id', 'name', 'iconPath', 'rarity']);
});

test('패치명 — 클라이언트 버전 +10, 부 번호 두 자리', () => {
  assert.equal(patchFromVersion('16.24.1'), '26.24');
  assert.equal(patchFromVersion('16.1.1'), '26.01');
  assert.equal(patchFromVersion('16.21'), '26.21');
  assert.equal(patchFromVersion('26.23'), '26.23');
  assert.equal(patchFromVersion(''), '');
});
