---
id: S-04
title: 구글 로그인 — 서버 경유 PKCE·ticket
wave: S1
status: todo
depends: S-02
owns: server/src/oauth/google/, server/test/oauth-google/
spec: auth.md §3, api.md §1 구글
---

# S-04 구글 로그인 — 서버 경유 PKCE·ticket

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
세 플랫폼이 같은 길로 쓰는 구글 로그인. SDK 없이 서버가 구글과 대화하고, 앱·웹엔 1회용 ticket만 건넨다.

## 체크리스트
- [ ] `GET /v1/auth/google/start` — 입력 검증(platform, challenge 43자 base64url, web이면 `return` 규칙), `auth_flows` 저장(state 32바이트, 서버용 PKCE verifier, 10분) → 302 구글(`openid email`, `code_challenge_method=S256`)
- [ ] `GET /v1/auth/google/callback` — state 조회·만료 확인 → code 교환 → id_token 검증(jose, 구글 JWKS, iss·aud·exp) → `email_verified === true`가 아니면 `#error=email_unverified` → `findOrCreateUser(GOOGLE, sub, email, true)` → ticket(32바이트, 해시 저장, 60초) → 302 앱 `augmentlab://auth?ticket=` / 웹 `<PUBLIC_WEB_ORIGIN><return>#ticket=`. 실패는 `error=<code>`로
- [ ] `POST /v1/auth/ticket` — ticket 해시 조회·만료·1회용 → `base64url(sha256(verifier)) == client_challenge` → `issueSession(platform)` → 행 삭제
- [ ] 개발 환경에서만 `return`에 `http://localhost:<포트>` 절대 주소 허용
- [ ] 구글 엔드포인트(토큰·JWKS)는 주입 가능한 `fetch`로 — 테스트는 로컬 키로 서명한 가짜 id_token
- [ ] 단위: challenge 계산, return 검증 / 통합: 정상 3플랫폼, state 만료, ticket 재사용·만료·verifier 불일치, email_verified false

## 완료 기준
- [ ] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [ ] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [ ] `bash docs/migration/status.sh diff S-04` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 사용자 확인
- [ ] (S-50 이후) 실제 구글 계정으로 웹·Android 로그인

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
