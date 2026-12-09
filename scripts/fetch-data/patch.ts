/**
 * 게임 클라이언트 버전 → 공식 패치명. DDragon·aram.gg는 16.24(.1)을 주고, 라이엇 공식 표기는 연도식 26.24다(+10).
 * 이미 연도식(20 이상)이면 그대로. 부 번호는 라이엇 표처럼 두 자리(16.1.1 → 26.01). 모양이 다르면 받은 값 그대로.
 */
export function patchFromVersion(version: string): string {
  const m = /^(\d+)\.(\d+)/.exec(version);
  if (!m) return version;
  const major = Number(m[1]);
  return `${major < 20 ? major + 10 : major}.${m[2]!.padStart(2, '0')}`;
}
