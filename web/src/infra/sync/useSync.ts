// 빌드 동기화 연결 지점 — 스텁(W-70). W-72가 채운다(spec/sync.md): 바뀌면 2초 뒤·탭이 보일 때·숨을 때 keepalive
/** 앱 셸이 한 번 부른다(AppShell) */
export function useSync(): void {}

/** 지금 한 번 동기화하고 끝날 때까지 기다린다(로그아웃 직전 등). 스텁은 바로 끝난다 */
export async function flushSync(): Promise<void> {}
