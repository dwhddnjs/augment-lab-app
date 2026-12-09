/**
 * Fetches champion and item data from Riot Data Dragon for ko_KR and en_US,
 * then writes them to data/ and bumps data/version.json.
 *
 * Run: node scripts/fetch-data/fetch-ddragon.ts — 끝나면 챔피언 스킬·아이템 stats 파싱·검수 페이지까지 이어서 돈다.
 * (DDragon의 raw `stats`(FlatHPPoolMod 등)는 앱이 읽지 않는 키라 파싱을 반드시 이어 해야 한다.)
 */

import { execFileSync } from 'child_process';
import fs from 'fs';
import path from 'path';
import { patchFromVersion } from './patch.ts';

const DATA = path.resolve(import.meta.dirname, '../../data');
const LOCALES = ['ko_KR', 'en_US'] as const;
const LOCALE_SUFFIX: Record<string, string> = { ko_KR: 'ko', en_US: 'en' };

async function fetchJson(url: string) {
  const res = await fetch(url);
  if (!res.ok) throw new Error(`fetch failed: ${url} (${res.status})`);
  return res.json();
}

async function getLatestVersion(): Promise<string> {
  const versions: string[] = await fetchJson('https://ddragon.leagueoflegends.com/api/versions.json');
  return versions[0];
}

async function fetchChampions(version: string, locale: string) {
  const data = await fetchJson(
    `https://ddragon.leagueoflegends.com/cdn/${version}/data/${locale}/champion.json`
  );
  return Object.values(data.data as Record<string, any>).map((c) => ({
    id: c.id,
    key: c.key,
    name: c.name,
    title: c.title,
    blurb: c.blurb,
    tags: c.tags,
    stats: c.stats,
    imageKey: c.image.full,
  }));
}

async function fetchItems(version: string, locale: string) {
  const data = await fetchJson(
    `https://ddragon.leagueoflegends.com/cdn/${version}/data/${locale}/item.json`
  );
  return Object.entries(data.data as Record<string, any>)
    .filter(([, item]) => item.gold?.purchasable && item.maps?.['11'] !== false)
    .map(([id, item]) => ({
      id,
      name: item.name,
      description: item.description,
      plaintext: item.plaintext ?? '',
      gold: item.gold,
      tags: item.tags ?? [],
      stats: item.stats ?? {},
      imageKey: item.image.full,
    }));
}

async function main() {
  console.log('Fetching latest Data Dragon version...');
  const version = await getLatestVersion();
  console.log(`Version: ${version}`);

  for (const locale of LOCALES) {
    const suffix = LOCALE_SUFFIX[locale];
    console.log(`\nFetching champions [${locale}]...`);
    const champions = await fetchChampions(version, locale);
    fs.writeFileSync(
      path.join(DATA, `champions.${suffix}.json`),
      JSON.stringify(champions, null, 2)
    );
    console.log(`  → ${champions.length} champions written`);

    console.log(`Fetching items [${locale}]...`);
    const items = await fetchItems(version, locale);
    fs.writeFileSync(
      path.join(DATA, `items.${suffix}.json`),
      JSON.stringify(items, null, 2)
    );
    console.log(`  → ${items.length} items written`);
  }

  // patch(마이페이지 "패치 버전")는 DDragon 버전에서 유도한다(16.24.1 → 26.24) — 크론이 사람 손 없이 올린다.
  const versionPath = path.join(DATA, 'version.json');
  const prev = JSON.parse(fs.readFileSync(versionPath, 'utf8'));
  fs.writeFileSync(
    versionPath,
    JSON.stringify({ ...prev, ddragonVersion: version, patch: patchFromVersion(version), generatedAt: new Date().toISOString() }, null, 2)
  );
  // 스킬 파일명은 새 버전을 따라야 하고, raw stats는 파싱해야 앱이 읽는다 — 빠뜨리지 않게 여기서 이어 돌린다.
  for (const next of ['fetch-champion-spells.ts', '../parse-item-stats.mjs', '../gen-data-check.mjs']) {
    console.log(`\n▶ ${next}`);
    execFileSync(process.execPath, [path.join(import.meta.dirname, next)], { stdio: 'inherit' });
  }
}

main().catch((e) => { console.error(e); process.exit(1); });
