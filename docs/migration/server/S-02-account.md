---
id: S-02
title: 계정 코어 — 연결 규칙·/me·로그아웃·탈퇴
wave: S1
status: done
depends: S-01
owns: server/src/account/, server/test/account/
spec: auth.md §5·§6, api.md §1 세션·계정
---

# S-02 계정 코어 — 연결 규칙·/me·로그아웃·탈퇴

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
"같은 검증된 이메일 = 같은 계정" 규칙과 계정 API를 만든다. 로그인 방식(S-03·04·05)은 모두 이 서비스를 부른다.

## 체크리스트
- [x] `AccountService.findOrCreateUser({provider, subject, email, emailVerified}) → userId` — `auth.md` §5 순서, 한 트랜잭션, 이메일 정규화(공백 제거 + 소문자) 순수 함수 분리
- [x] 동시에 같은 이메일로 두 번 가입(unique 위반) → 재조회로 같은 사용자 반환
- [x] `onBeforeDelete(hook)` — 탈퇴 직전 훅 목록(S-05가 애플 취소를 등록). 훅 실패는 로그만 남기고 탈퇴는 진행
- [x] `GET /v1/me` → `{id, email, providers}`
- [x] `POST /v1/auth/logout` → 이 세션만 삭제
- [x] `DELETE /v1/me` → 훅 → `users` 삭제(cascade) → 204
- [x] 통합: 이메일 연결(구글로 가입 후 같은 이메일 코드 → 같은 사용자, providers 2개), 미검증 이메일은 연결 안 함, 탈퇴 cascade(빌드·세션·identity 0행), 로그아웃 뒤 그 토큰 401·다른 세션은 유지

## 완료 기준
- [x] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [x] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [x] `bash docs/migration/status.sh diff S-02` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 계정 코어 완료

**한 일**
- `AccountService.findOrCreateUser` — `auth.md` §5 순서를 한 트랜잭션으로: ① `(provider, subject)` identity → ② 같은 검증 이메일 사용자에 identity 추가 → ③ 사용자 + identity 생성. 이메일은 `normalizeEmail`(공백 제거 + 소문자)로 맞춘 뒤 쓴다
- 이메일이 없거나 `emailVerified: false`면 ①에서 못 찾았을 때 **409 `email_unverified`**(연결도 생성도 안 함)
- 동시 가입: unique 위반(P2002)이면 트랜잭션을 한 번 더 돌려 같은 사용자를 돌려준다
- `GET /v1/me` → `{id, email, providers}`(identity 만든 순서, 소문자, 중복 없음) · `POST /v1/auth/logout` → 이 세션만 삭제 · `DELETE /v1/me` → 훅 전부(실패는 경고 로그만) → `users` 삭제 → cascade
- 테스트: 단위 3개(`normalizeEmail`), 통합 10개(같은 identity·이메일 연결·애플 이메일 없이 재로그인·미검증 거부·동시 3건·/me 401·로그아웃 뒤 그 토큰만 401·탈퇴 cascade 5개 표·훅 실패해도 탈퇴·다른 사람 유지)

**공개 API**
- `findOrCreateUser({provider, subject, email, emailVerified}) → Promise<userId>` — 이메일 코드는 `{provider:'EMAIL', subject: 정규화 이메일, email, emailVerified: true}`, 애플 재로그인은 `email: null`로 불러도 된다(identity가 있으면 찾는다. 없으면 409 → S-05가 400 `invalid_token`으로 바꿔 응답)
- `normalizeEmail(email)` — `src/account/normalize.ts`. S-03이 코드 저장·조회 키로 같은 함수를 쓴다
- `onBeforeDelete(hook)` — S-05가 모듈 시작 때(`onModuleInit`) 애플 취소를 등록
- `me(userId)`, `deleteUser(userId)`

**주의점**
- 로그에 이메일을 찍지 않는다(훅 실패도 메시지만)
- 로컬 검증은 PGlite(`npx prisma dev`)라 동시성 테스트는 사실상 직렬로 돈다. 진짜 경합은 CI(PostgreSQL 17)에서 본다

**사용자가 볼 것**
- 없음(화면은 I/A/W-71)


### 2026-12-09 · 한도 95%로 멈춤 — PR #288 열림, 머지 전

- 코드·테스트·기록은 끝났다. PR #288은 CI(S-08)가 dev에 들어가기 전이라 체크가 없다
- **다음 첫 행동**: S-08(#286) 머지 뒤 이 워크트리에서 `git fetch -q origin && git merge --no-edit origin/dev && git push` → `gh pr checks 288`에서 `server`(PostgreSQL 17) 초록 확인 → `gh pr merge 288 --merge` → 보드에 머지 한 줄(새로 시작가능: S-03·S-04·S-05) → 워크트리 정리
