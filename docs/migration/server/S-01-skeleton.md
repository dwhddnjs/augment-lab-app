---
id: S-01
title: 서버 골격 — 의존성·스키마·세션·모듈 자리·테스트 헬퍼
wave: S0
status: todo
depends: S-00
owns: server/
spec: api.md §0·§2, auth.md §1, docs/server/database.md
stubs: server/src/account/ (→ S-02), server/src/email/ (→ S-03), server/src/testing/ (→ S-03), server/src/oauth/google/ (→ S-04), server/src/oauth/apple/ (→ S-05), server/src/sync/ (→ S-06)
---

# S-01 서버 골격 — 의존성·스키마·세션·모듈 자리·테스트 헬퍼

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`server/`를 만들고 **바뀌지 않을 바닥**을 전부 고정한다: npm 의존성 전부, DB 스키마 전부와 첫 마이그레이션, 앱 진입점·모듈 등록, 세션 토큰·인증 가드, 오류 형식, 테스트 헬퍼, 개발용 Postgres. 이후 작업은 자기 모듈 폴더만 채운다.
이 작업이 머지되면 `server/` 중 아래 **계속 소유하는 파일**은 S-01 것으로 남고(바꾸려면 승격 후보), 모듈 폴더는 각 작업으로 넘어간다.
- 계속 소유: `server/package.json`·`package-lock.json`·`tsconfig*.json`·`nest-cli.json`·`vitest*.config.ts`·`aliases.ts`·`compose.dev.yml`·`prisma/`·`src/main.ts`·`src/app.module.ts`·`src/config.ts`·`src/db/`·`src/session/`·`src/common/`·`src/health/`·`test/helpers/`

## 체크리스트
- [ ] `server/package.json` — 의존성(이후 추가 금지): `@nestjs/{core,common,platform-express,config,throttler}`, `@nestjs/cli`, `prisma`·`@prisma/client`·`@prisma/adapter-pg`·`pg`, `jose`, `nodemailer`, `zod`, 개발 `typescript`·`vitest`·`unplugin-swc`·`@swc/core`·`@swc/cli`·`supertest`·`@types/{node,supertest,nodemailer,pg}`. 스크립트 `build`·`start`·`start:dev`(`nest start --watch -b swc`)·`typecheck`·`test`·`test:unit`·`test:int`·`db:up`·`db:migrate`·`prisma:generate`(`postinstall`에서도 실행)
- [ ] `aliases.ts` — 워크트리 slot(웹 `web/aliases.ts`와 같은 해시) → `ports.dev = 4000 + slot`, DB 이름 `aal_<slot>`·`aal_<slot>_test`
- [ ] `compose.dev.yml` — `name: aal-dev` 고정, `postgres:17`, 호스트 포트 `5433`(로컬 Postgres와 겹치지 않게), 이름 있는 볼륨. `db:up`은 이미 떠 있으면 그대로 두고, 워크트리 DB가 없으면 만든다
- [ ] `prisma/schema.prisma` — `docs/server/database.md`의 ERD 그대로: `users`(email citext unique, build_rev bigint 0), `identities`(provider enum, subject, email, apple_refresh_token; unique(provider, subject)), `sessions`(token_hash unique, platform enum, last_used_at, expires_at), `builds`(PK(user_id,id), payload jsonb null, rev bigint, deleted_at; index(user_id, rev)), `email_codes`(email, code_hmac, attempts, expires_at, created_at; index(email)), `auth_flows`(state PK, google_verifier, client_challenge, platform, return_to, user_id null, ticket_hash unique null, expires_at). 모든 FK `ON DELETE CASCADE`. `citext` 확장은 마이그레이션 SQL에서 켠다. 첫 마이그레이션 생성
- [ ] `src/config.ts` — zod로 환경 변수 검증(`DATABASE_URL`, `SESSION_PEPPER`, `CODE_PEPPER`, `PUBLIC_WEB_ORIGIN`, `API_PUBLIC_URL`, 메일·구글·애플 값은 선택 — 없으면 그 기능만 503). 테스트용 기본값은 `test/helpers`에
- [ ] `src/main.ts` — Express `trust proxy` 1, JSON 본문 1MB(넘으면 413 `too_large`), CORS(`api.md` §0), 전역 예외 필터 → `{error:{code}}`, 전역 속도 제한(throttler: 60/분, `/v1/auth/*` 20/분)
- [ ] `src/common/` — `zod` 검증 파이프(실패 → 400 `bad_request`), `ApiError(status, code)`
- [ ] `src/session/` — `issueSession(userId, platform) → Session`, 토큰 = 32바이트 base64url, 저장 = `sha256(token + SESSION_PEPPER)`, `SessionGuard`(Bearer → 사용자, 하루 한 번 last_used_at·expires_at 연장, 없거나 만료면 401 `unauthorized`), `@UserId()` 데코레이터, `revokeSession(token)`
- [ ] `src/health/` — `GET /healthz`(DB `SELECT 1`)
- [ ] 모듈 자리(stubs): `account`·`email`·`testing`(테스트 환경에서만 등록)·`oauth/google`·`oauth/apple`·`sync` — 각 모듈 파일 + 컨트롤러가 `api.md`의 경로를 **501 `not_implemented`**로 응답. `app.module.ts`에 전부 등록
- [ ] `src/account/` 자리에 `AccountService.findOrCreateUser(...)`·`onBeforeDelete(hook)` **시그니처만**(S-02가 채움, S-05가 탈퇴 훅을 등록) — 시그니처는 `auth.md` §5
- [ ] `test/helpers/` — `createTestApp()`(실제 Postgres 테스트 DB, 마이그레이션 적용), `resetDb()`, `signIn(email) → token`(세션 직접 발급), 가짜 시계 주입
- [ ] 테스트: 세션 토큰 해시·연장 단위 / `/healthz` 200, 가드 401, CORS, 413, 오류 형식 통합
- [ ] `server/README.md` — 명령 요약(자세한 건 `docs/migration/server/README.md`)

## 완료 기준
- [ ] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [ ] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [ ] `bash docs/migration/status.sh diff S-01` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 사용자 확인
- [ ] 없음(로컬 개발 환경만)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
