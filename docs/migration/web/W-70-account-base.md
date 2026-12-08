---
id: W-70
title: 웹 서버 연동 기반 — API·토큰·계정 상태·셸 연결 지점
wave: C0
status: todo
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
- [ ] `infra/api/client.ts` — `fetch`, `import.meta.env.VITE_API_URL`, Bearer, 오류 → `ApiError`, 401 → 로컬 로그아웃, `keepalive` 옵션
- [ ] `infra/account/account-store.ts` — `localStorage` 키 `session`(`infra/kv.ts` 안전 래퍼), `subscribe/getSnapshot`(+`useAccount()` 훅), `signIn`·`signOut(local)`·`deleteAccount()`, 다른 탭의 로그인·로그아웃을 `storage` 이벤트로 반영
- [ ] 테스트(Vitest): 오류 해석, 저장·복원, 다른 탭 이벤트
- [ ] 스텁: `features/mypage/account/AccountSection.tsx`(null 반환 → W-71), `infra/sync/useSync.ts`(빈 훅 → W-72)
- [ ] `app/AppShell.tsx` — `useSync()` 한 줄(클라이언트에서만)
- [ ] `features/mypage/MypagePage.tsx` — 맨 위에 `<AccountSection />` 한 줄
- [ ] `web/.env.production` — `VITE_API_URL=https://<이름>.duckdns.org`(S-50에서 실제 이름으로, 그 전엔 자리표시 + 주석). 로컬은 `web/.env.development.local`(git 무시)에 `http://localhost:<server dev 포트>`라고 주석으로 안내
- [ ] CSP를 쓰지 않으므로 `_headers`는 안 건드린다(W-73 소유)

## 사용자 확인
- [ ] 웹이 평소처럼 동작하고 마이페이지에 변화가 없다(스텁 단계)

## 완료 기준
- [ ] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [ ] 화면이 있으면 dev 서버에서 데스크톱·390 폭으로 한 번 보고 진행 기록에(웹 README §웹에서 다른 점)
- [ ] 사용자 노출 문구는 `L10n({ko, en})`, 색·간격은 `design/tokens.css` 변수만
- [ ] `bash docs/migration/status.sh diff W-70` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
