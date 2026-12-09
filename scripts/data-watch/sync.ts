/**
 * 수집일 한 번 (spec data-release.md §4.2) — data-sync.yml이 부른다. git·PR은 워크플로가 한다.
 *   감지 → 바뀐 것만 기존 스크립트 → iconUrl → 검사·검수 페이지 → PR 본문(BODY_FILE)
 *   바뀐 파일은 스테이징해 두고, GITHUB_OUTPUT에 changed=·review=
 * 외부 출처(위키·dtodo·CDragon)가 막혀도 멈추지 않는다 — 본문에 "미확인"으로 적고 review=true.
 *
 * Run: BODY_FILE=/tmp/body.md node scripts/data-watch/sync.ts [--all]
 */
import { execFileSync, spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { detect, type Step, type WatchState } from './detect.ts';

const ROOT = path.resolve(import.meta.dirname, '../..');
const DATA = path.join(ROOT, 'data');
const STATE = path.join(import.meta.dirname, 'state.json');
/** 이것만 바뀌었으면 자동 머지 — 통계(티어리스트)와 감지 상태 */
const AUTO_MERGE = /^(data\/tierlist[\w.-]*\.json|scripts\/data-watch\/state\.json)$/;

const readJson = (file: string) => JSON.parse(fs.readFileSync(file, 'utf8'));
const git = (...args: string[]) => execFileSync('git', args, { cwd: ROOT, encoding: 'utf8' });

/** node <스크립트> — 출력은 로그로 흘린다. 실패하면 stderr의 첫 오류 줄(스택 제외)을 메시지로 던진다 */
function node(script: string, args: string[] = []): string {
  console.log(`\n▶ ${script} ${args.join(' ')}`);
  const r = spawnSync(process.execPath, [path.join(ROOT, script), ...args], { cwd: ROOT, encoding: 'utf8', maxBuffer: 1 << 26 });
  process.stdout.write(r.stdout ?? '');
  process.stderr.write(r.stderr ?? '');
  if (r.status === 0) return r.stdout;
  const lines = `${r.stderr ?? ''}\n${r.stdout ?? ''}`.split('\n').map((l) => l.trim()).filter((l) => l && !l.startsWith('at '));
  throw Object.assign(new Error((lines[0] ?? `exit ${r.status}`).slice(0, 200)), { output: `${r.stdout ?? ''}${r.stderr ?? ''}` });
}

const STEPS: Record<Step, () => void> = {
  // 챔피언·아이템·스킬·아이템 스탯·검수 페이지까지 이어서 돈다. version.json patch도 여기서
  ddragon: () => node('scripts/fetch-data/fetch-ddragon.ts'),
  augments: () => {
    node('scripts/apply-mayhem-patch.mjs', ['--write']);
    node('scripts/tag-augment-modes.mjs', ['--write']);
    node('scripts/tidy-augment-text.mjs', ['--write']);
  },
  tierlist: () => {
    const before = fs.readFileSync(path.join(DATA, 'tierlist.json'), 'utf8');
    node('scripts/fetch-data/fetch-tierlist.ts');
    // generatedAt만 바뀐 거면 되돌린다 — 안 그러면 수집일마다 빈 PR
    const strip = (s: string) => JSON.stringify({ ...JSON.parse(s), generatedAt: null });
    const after = fs.readFileSync(path.join(DATA, 'tierlist.json'), 'utf8');
    if (strip(before) === strip(after)) fs.writeFileSync(path.join(DATA, 'tierlist.json'), before);
  },
};

async function main() {
  const reason = process.env.REASON ?? '수동';
  const state: WatchState = fs.existsSync(STATE) ? readJson(STATE) : {};
  const augIds = () => new Set((readJson(path.join(DATA, 'augments.ko.json')) as { id: string }[]).map((a) => a.id));
  const idsBefore = augIds();

  const fetchText = async (url: string) => {
    const r = await fetch(url);
    if (!r.ok) throw new Error(`${url} ${r.status}`);
    return r.text();
  };
  const found = await detect(fetchText, readJson(path.join(DATA, 'version.json')), state);
  const steps: Step[] = process.argv.includes('--all') ? ['ddragon', 'augments', 'tierlist'] : found.steps;
  console.log(`감지: DDragon ${found.latest} · 실행 ${steps.join(', ')}`);

  const unverified: string[] = [];
  for (const step of steps) {
    try {
      STEPS[step]();
      if (step === 'augments') fs.writeFileSync(STATE, `${JSON.stringify({ ...state, augmentsHash: found.augmentsHash }, null, 2)}\n`);
    } catch (e) {
      unverified.push(`${step}: ${(e as Error).message}`);
    }
  }
  node('scripts/fetch-data/augment-icon-urls.ts');

  let checks = '';
  if (steps.some((s) => s !== 'tierlist')) {
    for (const [script, args] of [['scripts/check-augment-data.mjs', []], ['scripts/tidy-augment-text.mjs', ['--selftest']]] as const) {
      try {
        checks += `$ node ${script} ${args.join(' ')}\n${node(script, [...args])}\n`;
      } catch (e) {
        checks += `$ node ${script} ${args.join(' ')}  ← 실패\n${(e as { output?: string }).output ?? ''}\n`;
        unverified.push(`검사 실패: ${script}`);
      }
    }
    node('scripts/gen-data-check.mjs'); // 검수 페이지(docs/index.html)는 데이터와 함께 커밋
  }

  // 바뀐 것을 스테이징한다 — 워크플로가 그대로 커밋한다
  const paths = ['data', 'docs', 'scripts/data-watch/state.json'].filter((p) => fs.existsSync(path.join(ROOT, p)));
  git('add', '-A', '--', ...paths);
  const changed = git('diff', '--cached', '--name-only').split('\n').filter(Boolean);
  const review = unverified.length > 0 || changed.some((f) => !AUTO_MERGE.test(f));
  const newIds = [...augIds()].filter((id) => !idsBefore.has(id));

  const body = [
    `자동 데이터 수집 — ${reason} · DDragon ${found.latest} · 실행: ${steps.join(', ')}`,
    '',
    review ? '**사람 확인 필요** (`data:review`) — 아래 "확인할 것"' : '티어리스트만 바뀜 → CI 통과 뒤 자동 머지',
    '',
    '## 바뀐 파일',
    '```',
    git('diff', '--cached', '--stat').trimEnd() || '(없음)',
    '```',
    ...(newIds.length ? ['', `## 새 증강 ${newIds.length}개`, newIds.map((id) => `- \`${id}\``).join('\n')] : []),
    ...(unverified.length ? ['', '## 미확인 (외부 출처 실패 — 다음 수집일에 다시 시도하거나 손으로 돌린다)', ...unverified.map((u) => `- ${u}`)] : []),
    ...(checks ? ['', '<details><summary>검사 출력</summary>', '', '```', checks.trim(), '```', '</details>'] : []),
    ...(review
      ? [
          '',
          '## 확인할 것 (`.agents/skills/augment-check/SKILL.md`)',
          '- [ ] 새 증강 설명 ko/en을 손으로 다듬고 id를 `docs/desc-edited.json`에 — 카드 6줄·130자',
          '- [ ] 직전 패치 노트의 아수라장 증강 수치 변경을 설명에 반영',
          '- [ ] 컬러 아이콘이 없는 새 증강은 `data/img/<id>.png` 추가 → `node scripts/fetch-data/augment-icon-urls.ts`',
          '- [ ] 개수가 바뀌었으면 `check-augment-data.mjs` `EXPECTED`와 앱 스냅샷 테스트(개수·해시) 갱신',
          '- [ ] 아이템 id가 바뀌었으면 `aram-item-ids.json`·옛 빌드 id 대응(삭제로 단정하지 말 것)',
          '- [ ] `node scripts/gen-data-check.mjs` 재생성 → 검수 페이지 눈으로 확인 → CI 4개 통과 뒤 머지',
        ]
      : []),
  ].join('\n');
  if (process.env.BODY_FILE) fs.writeFileSync(process.env.BODY_FILE, `${body}\n`);
  else console.log(`\n${body}`);
  const out = `changed=${changed.length > 0}\nreview=${review}\n`;
  if (process.env.GITHUB_OUTPUT) fs.appendFileSync(process.env.GITHUB_OUTPUT, out);
  console.log(out);
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
