/**
 * 무엇을 다시 받을지 (spec data-release.md §4.2-1). 네트워크는 주입 — 테스트는 가짜 응답.
 *  - DDragon versions.json[0] ≠ data/version.json ddragonVersion → 'ddragon'(챔피언·아이템·스킬)
 *  - CDragon 증강 목록(augment-lists + cherry-augments) 해시 ≠ state.json → 'augments'(증강 수집·태깅·정리)
 *  - 티어리스트는 통계라 매번 'tierlist'
 */
import { createHash } from 'node:crypto';

export type Step = 'ddragon' | 'augments' | 'tierlist';
export type WatchState = { augmentsHash?: string };

const CDRAGON = 'https://raw.communitydragon.org/latest/plugins/rcp-be-lol-game-data/global/default/v1';
export const SOURCES = {
  versions: 'https://ddragon.leagueoflegends.com/api/versions.json',
  augmentLists: `${CDRAGON}/augment-lists.json`,
  cherryAugments: `${CDRAGON}/cherry-augments.json`,
};

export async function detect(fetchText: (url: string) => Promise<string>, current: { ddragonVersion: string }, state: WatchState) {
  const [versions, lists, cherry] = await Promise.all([SOURCES.versions, SOURCES.augmentLists, SOURCES.cherryAugments].map(fetchText));
  const latest = (JSON.parse(versions!) as string[])[0];
  if (!latest) throw new Error('DDragon versions.json 비어 있음');
  const augmentsHash = createHash('sha256').update(lists!).update('\n').update(cherry!).digest('hex');
  const steps: Step[] = [];
  if (latest !== current.ddragonVersion) steps.push('ddragon');
  if (augmentsHash !== state.augmentsHash) steps.push('augments');
  steps.push('tierlist');
  return { steps, latest, augmentsHash };
}
