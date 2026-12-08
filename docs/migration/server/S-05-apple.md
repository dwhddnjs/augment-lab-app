---
id: S-05
title: 애플 로그인 — 토큰 검증·code 교환·탈퇴 취소
wave: S1
status: todo
depends: S-02
owns: server/src/oauth/apple/, server/test/oauth-apple/
spec: auth.md §4, api.md §1 애플
---

# S-05 애플 로그인 — 토큰 검증·code 교환·탈퇴 취소

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
iOS "Apple로 로그인". 앱스토어 필수 요건(탈퇴 시 애플 토큰 취소)까지.

## 체크리스트
- [ ] `POST /v1/auth/apple` — identityToken 검증(jose, 애플 JWKS, iss·aud `com.augmentlab`·exp, `nonce == sha256(rawNonce)` hex), `email_verified`는 `true`·`"true"` 둘 다 참
- [ ] 이메일이 없고 identity도 없으면 400 `invalid_token`
- [ ] 처음 연결이면 `authorizationCode` → 애플 `/auth/token` 교환(client_secret = .p8 ES256 JWT, 6개월 이하 유효) → refresh token을 AES-256-GCM(`APPLE_TOKEN_KEY`)으로 암호화해 저장. 교환 실패는 로그인을 막지 않는다(로그만)
- [ ] `onBeforeDelete` 훅 등록 — 애플 identity가 있으면 `/auth/revoke`(refresh token)
- [ ] 애플 엔드포인트는 주입 가능한 `fetch`, 테스트는 로컬 키
- [ ] 단위: client_secret JWT 모양, 암·복호화 왕복 / 통합: 정상, nonce 불일치, aud 틀림, 문자열 "true", 탈퇴 시 revoke 호출

## 완료 기준
- [ ] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [ ] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [ ] `bash docs/migration/status.sh diff S-05` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 사용자 확인
- [ ] (S-50 이후) 실기기 iOS에서 Apple 로그인 → 탈퇴 → 설정 > Apple ID > 앱 연결 목록에서 사라짐

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
