---
id: S-05
title: 애플 로그인 — 토큰 검증·code 교환·탈퇴 취소
wave: S1
status: done
depends: S-02
owns: server/src/oauth/apple/, server/test/oauth-apple/
spec: auth.md §4, api.md §1 애플
---

# S-05 애플 로그인 — 토큰 검증·code 교환·탈퇴 취소

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
iOS "Apple로 로그인". 앱스토어 필수 요건(탈퇴 시 애플 토큰 취소)까지.

## 체크리스트
- [x] `POST /v1/auth/apple` — identityToken 검증(jose, 애플 JWKS, iss·aud `com.augmentlab`·exp, `nonce == sha256(rawNonce)` hex), `email_verified`는 `true`·`"true"` 둘 다 참
- [x] 이메일이 없고 identity도 없으면 400 `invalid_token`
- [x] 처음 연결이면 `authorizationCode` → 애플 `/auth/token` 교환(client_secret = .p8 ES256 JWT, 6개월 이하 유효) → refresh token을 AES-256-GCM(`APPLE_TOKEN_KEY`)으로 암호화해 저장. 교환 실패는 로그인을 막지 않는다(로그만)
- [x] `onBeforeDelete` 훅 등록 — 애플 identity가 있으면 `/auth/revoke`(refresh token)
- [x] 애플 엔드포인트는 주입 가능한 `fetch`, 테스트는 로컬 키
- [x] 단위: client_secret JWT 모양, 암·복호화 왕복 / 통합: 정상, nonce 불일치, aud 틀림, 문자열 "true", 탈퇴 시 revoke 호출

## 완료 기준
- [x] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [x] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [x] `bash docs/migration/status.sh diff S-05` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 사용자 확인
- [ ] (S-50 이후) 실기기 iOS에서 Apple 로그인 → 탈퇴 → 설정 > Apple ID > 앱 연결 목록에서 사라짐

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 애플 로그인 — 진짜 애플 키로는 못 해 봄(키 없음)

**한 일**
- `src/oauth/apple/apple-crypto.ts`(순수): `clientSecret`(.p8 ES256, `kid`, iss=팀·sub=앱·aud=`https://appleid.apple.com`, 부를 때마다 5분짜리 — 6개월 상한보다 훨씬 짧게)·`seal`/`open`(AES-256-GCM, `iv.tag.암호문` base64url, 키는 base64 32바이트)·`sha256Hex`. 단위 4개(JWT 모양·서명 검증, 왕복·매번 다른 암호문, 다른 키·위조·형식 오류 거부, nonce 해시 고정값)
- `src/oauth/apple/apple.service.ts`
  - `AppleIo`: 바깥과 닿는 두 필드 `fetch`·`jwks`(기본은 애플 `/auth/keys` 원격 JWKS). 테스트는 `t.app.get(AppleIo)`의 필드를 로컬 키·가짜 fetch로 바꾼다(테스트 헬퍼를 안 고치려고)
  - `signIn`: `jwtVerify`(RS256만, iss·aud=`APPLE_CLIENT_ID`·exp, 시각은 `Clock`) → `nonce == sha256(rawNonce)` → `email_verified`는 `true`·`"true"` → `findOrCreateUser(APPLE)`. 이메일 없이 연결도 없으면 409 대신 400 `invalid_token` → identity에 refresh token이 없으면 code 교환(실패는 경고 로그만, 다음 로그인 때 다시) → `issueSession(ios)`
  - 탈퇴: 생성자에서 `accounts.onBeforeDelete` 등록 → 애플 identity의 refresh token을 풀어 `/auth/revoke`. 실패는 AccountService가 경고만 남기고 탈퇴 계속
  - 애플 설정(`APPLE_TEAM_ID`·`KEY_ID`·`PRIVATE_KEY`·`TOKEN_KEY`)이 없으면 503 `not_configured`
- 통합 9개: 첫 로그인(교환 요청 본문·암호화 저장·IOS 세션)·두 번째는 이메일 없이 같은 사용자·기존 이메일 사용자에 연결·거부 6종(nonce·aud·iss·만료·다른 키 서명·이메일 없는 첫 로그인)·교환 실패해도 로그인 후 재교환·탈퇴 때 revoke(실패해도 삭제)·애플 없는 사용자 탈퇴엔 호출 없음·입력 거부·키 없는 서버 503

**주의점**
- jose 6은 ESM 전용이지만 Node 22의 `require(esm)`로 CJS 빌드에서 그대로 쓴다(Dockerfile도 node:22)
- 오류 로그엔 애플 응답 본문 대신 상태 코드만 남긴다
- 못 함: 진짜 애플 키로 왕복 — 사용자의 Apple Developer 키(.p8)가 아직 없다(`docs/server/setup-accounts.md` §5). I-71에서 실기기 로그인으로 확인한다

**사용자가 볼 것**
- 없음(I-71의 애플 버튼에서)

