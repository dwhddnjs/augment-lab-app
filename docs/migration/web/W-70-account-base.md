---
id: W-70
title: 웹 서버 연동 기반 — API·토큰·계정 상태·셸 연결 지점
wave: C0
status: done
depends: S-00
owns: web/src/infra/api/, web/src/infra/account/, web/src/features/mypage/MypagePage.tsx, web/src/app/AppShell.tsx, web/.env.production
spec: api.md §0·§2, auth.md §1·§6, server/README.md §스텁 계약
app: I-70, A-70
stubs: web/src/features/mypage/account/AccountSection.tsx (→ W-71), web/src/infra/sync/useSync.ts (→ W-72)
---

# W-70 웹 서버 연동 기반 — API·토큰·계정 상태·셸 연결 지점

> 시작 전에 `docs/migration/README.md` §세션 규칙, `docs/migration/web/README.md` §웹에서 다른 점·§멀티 세션, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `web/<ID>`. 수정은 `owns` 경로와 이 파일만 한다. 새 npm 패키지 금지.

## 목표
I-70과 같은 바닥과 연결 지점. 이후 W-71·72는 셸을 건드리지 않는다.

## 체크리스트
- [x] `infra/api/client.ts` — `fetch`, `import.meta.env.VITE_API_URL`, Bearer, 오류 → `ApiError`, 401 → 로컬 로그아웃, `keepalive` 옵션
- [x] `infra/account/account-store.ts` — `localStorage` 키 `session`(`infra/kv.ts` 안전 래퍼), `subscribe/getSnapshot`(+`useAccount()` 훅), `signIn`·`signOut(local)`·`deleteAccount()`, 다른 탭의 로그인·로그아웃을 `storage` 이벤트로 반영
- [x] 테스트(Vitest): 오류 해석, 저장·복원, 다른 탭 이벤트
- [x] 스텁: `features/mypage/account/AccountSection.tsx`(null 반환 → W-71), `infra/sync/useSync.ts`(빈 훅 → W-72)
- [x] `app/AppShell.tsx` — `useSync()` 한 줄(클라이언트에서만)
- [x] `features/mypage/MypagePage.tsx` — 맨 위에 `<AccountSection />` 한 줄
- [x] `web/.env.production` — `VITE_API_URL=https://<이름>.duckdns.org`(S-50에서 실제 이름으로, 그 전엔 자리표시 + 주석). 로컬은 `web/.env.development.local`(git 무시)에 `http://localhost:<server dev 포트>`라고 주석으로 안내
- [x] CSP를 쓰지 않으므로 `_headers`는 안 건드린다(W-73 소유)

## 사용자 확인
- [ ] 웹이 평소처럼 동작하고 마이페이지에 변화가 없다(스텁 단계)

## 완료 기준
- [x] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [x] 화면이 있으면 dev 서버에서 데스크톱·390 폭으로 한 번 보고 진행 기록에(웹 README §웹에서 다른 점)
- [x] 사용자 노출 문구는 `L10n({ko, en})`, 색·간격은 `design/tokens.css` 변수만
- [x] `bash docs/migration/status.sh diff W-70` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 서버 연동 기반 — API·계정 저장소·스텁 2개·셸 연결

**한 일**
- `infra/api/client.ts`: `API_URL`(`VITE_API_URL`, 끝 `/` 제거), `ApiError(status, code, retryAfter?)`, `toApiError`(`{error:{code}}` 아니면 `http_<status>`, 429면 `Retry-After`), `createApiClient({baseUrl, auth, fetch?})` → `request(method, path, body?, {keepalive})`. 네트워크 실패는 `status 0 network`, 주소 없음은 `status 0 not_configured`. **401은 보낸 토큰이 지금 토큰일 때만** 로컬 로그아웃(요청 도중 다른 계정으로 바뀐 경우 새 세션 보호)
- `infra/account/account-store.ts`: `localStorage` `session`(kv 래퍼) → 상태 `signedOut{expired}` / `signedIn{user}`. `signIn(session)`·`signOut({local?})`(서버 `POST /v1/auth/logout` keepalive, 실패해도 진행)·`deleteAccount()`(`DELETE /v1/me` 성공 때만 지움)·`dismissExpired()`·`token()`·`api`. 지우는 건 `session`·`sync:state`뿐 — 빌드는 남는다. 같은 원문이면 같은 스냅샷 객체(useSyncExternalStore). 다른 탭은 kv `storage` 이벤트로
- 스텁: `features/mypage/account/AccountSection.tsx`(null → W-71), `infra/sync/useSync.ts`(`useSync()` 빈 훅 + `flushSync()` 바로 끝남 → W-72)
- 연결: `AppShell`에 `useSync()` 한 줄, `MypagePage` 제목 아래 `<AccountSection />` 한 줄
- `web/.env.production`: `VITE_API_URL=` **빈 값** + 주석. 자리표시로 남의 DuckDNS 이름을 두면 이메일·토큰이 거기로 갈 수 있어서 비웠다 → S-50에서 실제 주소
- 테스트 14개: 오류 해석 4종·Bearer/JSON/keepalive·헤더 없음/204·네트워크/not_configured·401 세 경우 / 세션 모양 검사·저장·복원·같은 스냅샷·깨진 값·로그아웃(서버 실패에도, 빌드 남김)·로컬 로그아웃·탈퇴 실패/성공·401 expired·다른 탭

**공개 API (W-71·W-72가 쓸 것)**
- `import { accountStore, api, useAccount, type Session } from '…/infra/account/account-store.ts'`
- `api.request<T>('POST', '/v1/auth/email/verify', body)` — Bearer 자동. 로그인 응답 `Session`은 `accountStore.signIn(session)`
- 로그아웃 버튼: `await flushSync(); await accountStore.signOut()`(auth.md §6 "마지막 동기화 1번"). W-72가 `flushSync`를 채운다
- `useAccount()` → `{status:'signedOut', expired}`이면 expired일 때 "다시 로그인해 주세요" 한 번 → `accountStore.dismissExpired()`

**확인**
- `typecheck`·단위 310개·`build`(HTML 834장)·e2e 94개 통과. 화면 변화가 없는 단계(스텁이 null)라 브라우저 확인은 W-71에서

**주의점**
- `accountStore`는 아직 번들에 안 들어간다(스텁이 import하지 않음) — W-71·W-72가 import하면 들어간다
- 서버 CORS는 `PUBLIC_WEB_ORIGIN`·Pages 프리뷰·(개발) localhost만 허용 — 로컬은 `web/.env.development.local`에 서버 dev 주소

