---
id: S-02
title: 계정 코어 — 연결 규칙·/me·로그아웃·탈퇴
wave: S1
status: todo
depends: S-01
owns: server/src/account/, server/test/account/
spec: auth.md §5·§6, api.md §1 세션·계정
---

# S-02 계정 코어 — 연결 규칙·/me·로그아웃·탈퇴

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
"같은 검증된 이메일 = 같은 계정" 규칙과 계정 API를 만든다. 로그인 방식(S-03·04·05)은 모두 이 서비스를 부른다.

## 체크리스트
- [ ] `AccountService.findOrCreateUser({provider, subject, email, emailVerified}) → userId` — `auth.md` §5 순서, 한 트랜잭션, 이메일 정규화(공백 제거 + 소문자) 순수 함수 분리
- [ ] 동시에 같은 이메일로 두 번 가입(unique 위반) → 재조회로 같은 사용자 반환
- [ ] `onBeforeDelete(hook)` — 탈퇴 직전 훅 목록(S-05가 애플 취소를 등록). 훅 실패는 로그만 남기고 탈퇴는 진행
- [ ] `GET /v1/me` → `{id, email, providers}`
- [ ] `POST /v1/auth/logout` → 이 세션만 삭제
- [ ] `DELETE /v1/me` → 훅 → `users` 삭제(cascade) → 204
- [ ] 통합: 이메일 연결(구글로 가입 후 같은 이메일 코드 → 같은 사용자, providers 2개), 미검증 이메일은 연결 안 함, 탈퇴 cascade(빌드·세션·identity 0행), 로그아웃 뒤 그 토큰 401·다른 세션은 유지

## 완료 기준
- [ ] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [ ] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [ ] `bash docs/migration/status.sh diff S-02` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
