/**
 * data/img/<증강 id>.png 가 있는 증강에 iconUrl(발행 주소)을 단다 — 원본 CDN에 컬러 아이콘이 없는 새 증강용.
 * 파일이 사라지면 iconUrl도 뺀다. 웹 배포가 data/img/ 를 /data/v1/img/ 로 같이 올린다(spec data-release.md §1).
 *
 * Run: node scripts/fetch-data/augment-icon-urls.ts
 */
import fs from 'node:fs';
import path from 'node:path';

export const ICON_BASE = 'https://augmentlab.pages.dev/data/v1/img/';

type Augment = { id: string; iconPath: string; iconUrl?: string } & Record<string, unknown>;

/** 순수 — iconUrl을 iconPath 바로 뒤에 넣거나 뺀다. 바뀐 개수도 준다 */
export function withIconUrls(augments: Augment[], images: ReadonlySet<string>): { augments: Augment[]; changed: number } {
  let changed = 0;
  const out = augments.map((a) => {
    const want = images.has(`${a.id}.png`) ? ICON_BASE + `${a.id}.png` : undefined;
    if (a.iconUrl === want) return a;
    changed++;
    const next: Augment = {} as Augment;
    for (const [k, v] of Object.entries(a)) {
      if (k === 'iconUrl') continue;
      next[k] = v;
      if (k === 'iconPath' && want) next.iconUrl = want;
    }
    return next;
  });
  return { augments: out, changed };
}

if (import.meta.main) {
  const data = path.resolve(import.meta.dirname, '../../data');
  const imgDir = path.join(data, 'img');
  const images = new Set(fs.existsSync(imgDir) ? fs.readdirSync(imgDir).filter((n) => n.endsWith('.png')) : []);
  for (const loc of ['ko', 'en']) {
    const file = path.join(data, `augments.${loc}.json`);
    const { augments, changed } = withIconUrls(JSON.parse(fs.readFileSync(file, 'utf8')), images);
    if (changed) fs.writeFileSync(file, `${JSON.stringify(augments, null, 2)}\n`);
    console.log(`iconUrl ${loc}: ${changed}개 바뀜 (data/img ${images.size}장)`);
  }
}
