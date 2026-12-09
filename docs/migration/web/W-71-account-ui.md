---
id: W-71
title: 웹 로그인·로그아웃·탈퇴 화면
wave: C1
status: done
depends: W-70
owns: web/src/features/mypage/account/
spec: auth.md §2·§3·§6
app: I-71, A-71
---

# W-71 웹 로그인·로그아웃·탈퇴 화면

> 시작 전에 `docs/migration/README.md` §세션 규칙, `docs/migration/web/README.md` §웹에서 다른 점·§멀티 세션, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `web/<ID>`. 수정은 `owns` 경로와 이 파일만 한다. 새 npm 패키지 금지.

## 목표
마이페이지 계정 섹션과 로그인 대화상자. 웹에는 Apple 로그인이 없다. **Google Play 요건: 앱 밖 계정 삭제 경로**가 여기다.

## 체크리스트
- [x] `AccountSection` — I-71과 같은 행(로그인 / 이메일·로그아웃·계정 삭제)
- [x] 로그인 `<dialog>` — Google 버튼 · 구분선 · 이메일 → 코드 6자리(`autocomplete="one-time-code"`, `inputmode="numeric"`), 60초 다시 보내기, Esc로 닫기
- [x] Google: verifier·challenge(Web Crypto, 단위 테스트) → `sessionStorage`에 verifier → `location.assign(<API>/v1/auth/google/start?platform=web&challenge=…&return=<지금 로케일 경로>/mypage)` → 돌아오면 `#ticket`/`#error` 읽고 즉시 `history.replaceState`로 지움 → `POST /v1/auth/ticket`
- [x] 오류 문구(ko·en), 로그아웃 전 `flush`, 탈퇴 확인창(`auth.md` §6 문구)
- [ ] e2e: 이메일 로그인 대화상자 흐름은 S-11이 서버와 함께 본다 — 여기선 API를 가로채(`page.route`) 대화상자 단계만

## 사용자 확인
- [ ] 데스크톱·모바일 폭에서 로그인 대화상자가 자연스럽다

## 완료 기준
- [x] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [x] 화면이 있으면 dev 서버에서 데스크톱·390 폭으로 한 번 보고 진행 기록에(웹 README §웹에서 다른 점)
- [x] 사용자 노출 문구는 `L10n({ko, en})`, 색·간격은 `design/tokens.css` 변수만
- [x] `bash docs/migration/status.sh diff W-71` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — `design/Icon.tsx`: 로그아웃 기호(`rectangle.portrait.and.arrow.right` → MCI `logout`)가 표에 없어 `AccountSection`에 SVG로 직접 그렸다
- (보류 — 앱에도 없는 에셋이라 만들지 않음) Google 로고(브랜드 색) — 색 리터럴 검사 때문에 `design/` 쪽에 두어야 한다

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 계정 섹션·로그인 시트·구글 왕복·탈퇴

**한 일**
- `AccountSection.tsx`: 로그아웃 상태 "로그인"(설명 "웹과 앱에서 같은 빌드를 봅니다") 행 → 시트 / 로그인 상태: 이메일, 로그아웃(`flushSync()` → `accountStore.signOut()`), 계정 삭제(빨간 글자 `--status-danger`, 데이터 관리 초기화와 같은 색) → 확인창(auth.md §6 문구) → `deleteAccount()`. 401로 풀렸으면 "다시 로그인" 알림 한 번. 로그아웃 기호는 아이콘 표에 없어 Material "logout" SVG를 직접(currentColor)
- `LoginSheet.tsx`: 공용 `Sheet`(Esc·바깥 누름으로 닫힘) — Google 버튼 · 또는 · 이메일 → 6자리 코드(`one-time-code`·`numeric`, 6자리가 차면 바로 확인), 60초 다시 보내기 카운트다운(429면 `Retry-After`초), 이메일 바꾸기, 오류는 `role=alert`. 모바일은 내용 높이만큼 아래에서, 데스크톱은 폭 440 가운데 패널
- 구글(`google.ts`): `newVerifier`(32바이트)·`challengeOf`(Web Crypto S256)·`googleStartUrl`·`readAuthHash`. verifier는 `sessionStorage` `auth:verifier` → `location.assign(<API>/v1/auth/google/start?platform=web&challenge&return=/mypage|/en/mypage)`(개발 서버면 `http://localhost:<포트>/…` 절대 주소) → 돌아오면 `#ticket`/`#error`를 읽고 **즉시 `history.replaceState`로 지움** → `POST /v1/auth/ticket`
- `strings.ts`: ko·en 문구 + `errorText`(invalid_code·rate_limited(n초)·daily_mail_limit(→ Google 안내)·network·not_configured·email_unverified·google_failed·expired/invalid_ticket·cancelled는 조용히·그 밖 unknown)
- 테스트 9개: PKCE(RFC 7636 부록 B 값)·verifier 모양·시작 주소·해시 읽기 / 오류 → 문구

**확인 (진짜 서버와 브라우저로)**
- 이 워크트리 서버를 테스트 모드로 띄우고(`NODE_ENV=test`, PGlite DB `aal_12`, :4012) 웹 dev(:5185, `VITE_API_URL`은 `.env.development.local` — 확인 뒤 지움)를 Playwright(chromium)로 굴렸다
  - 데스크톱 1440: 로그인 시트 → 이메일 → 코드 화면 → 틀린 코드 "코드가 맞지 않거나 만료됐어요…" → `/test/mailbox`의 코드 → 로그인 상태(이메일·로그아웃·계정 삭제) → 새로고침해도 유지 → 로그아웃 → `session` 없음
  - 390: 같은 흐름 → 계정 삭제 확인창 → 삭제 → `session` 없음
  - `/en/mypage#error=email_unverified` → 해시가 바로 비고 영어 알림
  - 같은 이메일을 60초 안에 다시 보내면 429로 코드 화면에 못 감(제한이 의도대로 동작)
  - 콘솔 오류는 틀린 코드 요청의 400 한 줄뿐
- 스크린샷으로 본 것: 모바일 시트가 처음엔 화면 위까지 차 아래가 텅 비어 → 내용 높이로 바꿈. 로그인 상태 행·데스크톱 두 열 배치는 다른 섹션과 같은 모양
- `typecheck`·단위 315개·`build`·e2e 94개 통과

**못 한 것**
- 체크리스트의 `page.route` e2e: 운영 빌드는 `VITE_API_URL`이 비어 요청 전에 `not_configured`라 가로챌 요청이 없고, `web/e2e/`는 이 작업 owns 밖이다 → S-11이 서버를 띄워 같은 흐름을 본다(위 수동 확인 순서 그대로)
- 진짜 구글 왕복: 구글 OAuth 클라이언트가 아직 없다(S-50)

**주의점**
- Google 버튼에 로고가 없다(브랜드 색이 색 리터럴 검사에 걸림). 구글 브랜드 가이드는 로고를 권한다 → 필요하면 `design/`에 로고 토큰을 두는 승격 후보

