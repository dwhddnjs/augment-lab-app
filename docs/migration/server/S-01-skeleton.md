---
id: S-01
title: 서버 골격 — 의존성·스키마·세션·모듈 자리·테스트 헬퍼
wave: S0
status: done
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
- [x] `server/package.json` — 의존성(이후 추가 금지): `@nestjs/{core,common,platform-express,config,throttler}`, `@nestjs/cli`, `prisma`·`@prisma/client`·`@prisma/adapter-pg`·`pg`, `jose`, `nodemailer`, `zod`, 개발 `typescript`·`vitest`·`unplugin-swc`·`@swc/core`·`@swc/cli`·`supertest`·`@types/{node,supertest,nodemailer,pg}`. 스크립트 `build`·`start`·`start:dev`(`nest start --watch -b swc`)·`typecheck`·`test`·`test:unit`·`test:int`·`db:up`·`db:migrate`·`prisma:generate`(`postinstall`에서도 실행)
- [x] `aliases.ts` — 워크트리 slot(웹 `web/aliases.ts`와 같은 해시) → `ports.dev = 4000 + slot`, DB 이름 `aal_<slot>`·`aal_<slot>_test`
- [x] `compose.dev.yml` — `name: aal-dev` 고정, `postgres:17`, 호스트 포트 `5433`(로컬 Postgres와 겹치지 않게), 이름 있는 볼륨. `db:up`은 이미 떠 있으면 그대로 두고, 워크트리 DB가 없으면 만든다
- [x] `prisma/schema.prisma` — `docs/server/database.md`의 ERD 그대로: `users`(email citext unique, build_rev bigint 0), `identities`(provider enum, subject, email, apple_refresh_token; unique(provider, subject)), `sessions`(token_hash unique, platform enum, last_used_at, expires_at), `builds`(PK(user_id,id), payload jsonb null, rev bigint, deleted_at; index(user_id, rev)), `email_codes`(email, code_hmac, attempts, expires_at, created_at; index(email)), `auth_flows`(state PK, google_verifier, client_challenge, platform, return_to, user_id null, ticket_hash unique null, expires_at). 모든 FK `ON DELETE CASCADE`. `citext` 확장은 마이그레이션 SQL에서 켠다. 첫 마이그레이션 생성
- [x] `src/config.ts` — zod로 환경 변수 검증(`DATABASE_URL`, `SESSION_PEPPER`, `CODE_PEPPER`, `PUBLIC_WEB_ORIGIN`, `API_PUBLIC_URL`, 메일·구글·애플 값은 선택 — 없으면 그 기능만 503). 테스트용 기본값은 `test/helpers`에
- [x] `src/main.ts` — Express `trust proxy` 1, JSON 본문 1MB(넘으면 413 `too_large`), CORS(`api.md` §0), 전역 예외 필터 → `{error:{code}}`, 전역 속도 제한(throttler: 60/분, `/v1/auth/*` 20/분)
- [x] `src/common/` — `zod` 검증 파이프(실패 → 400 `bad_request`), `ApiError(status, code)`
- [x] `src/session/` — `issueSession(userId, platform) → Session`, 토큰 = 32바이트 base64url, 저장 = `sha256(token + SESSION_PEPPER)`, `SessionGuard`(Bearer → 사용자, 하루 한 번 last_used_at·expires_at 연장, 없거나 만료면 401 `unauthorized`), `@UserId()` 데코레이터, `revokeSession(token)`
- [x] `src/health/` — `GET /healthz`(DB `SELECT 1`)
- [x] 모듈 자리(stubs): `account`·`email`·`testing`(테스트 환경에서만 등록)·`oauth/google`·`oauth/apple`·`sync` — 각 모듈 파일 + 컨트롤러가 `api.md`의 경로를 **501 `not_implemented`**로 응답. `app.module.ts`에 전부 등록
- [x] `src/account/` 자리에 `AccountService.findOrCreateUser(...)`·`onBeforeDelete(hook)` **시그니처만**(S-02가 채움, S-05가 탈퇴 훅을 등록) — 시그니처는 `auth.md` §5
- [x] `test/helpers/` — `createTestApp()`(실제 Postgres 테스트 DB, 마이그레이션 적용), `resetDb()`, `signIn(email) → token`(세션 직접 발급), 가짜 시계 주입
- [x] 테스트: 세션 토큰 해시·연장 단위 / `/healthz` 200, 가드 401, CORS, 413, 오류 형식 통합
- [x] `server/README.md` — 명령 요약(자세한 건 `docs/migration/server/README.md`)

## 완료 기준
- [x] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [x] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [x] `bash docs/migration/status.sh diff S-01` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 사용자 확인
- [x] 없음(로컬 개발 환경만)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — `docs/migration/spec/api.md` §0 오류 표에 **503 `not_configured`** 한 줄(메일·구글·애플 키가 서버에 없을 때 그 기능만. S-03·04·05가 쓴다). `/v1` 필드 추가라 클라이언트 영향 없음
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — `docs/migration/server/README.md` 명령 주석의 `server/aliases.ts` → `server/aliases.mts`, "Docker가 없으면 `PG_ADMIN_URL`" 한 줄

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 골격 완료

**한 일**
- `server/` 전체: NestJS 11.2 · Prisma 7.10(`prisma-client` 생성기 → `src/db/generated/`, git 무시, `postinstall`에서 생성) · `@prisma/adapter-pg` · zod 4 · throttler 6. `npm audit --omit=dev`의 high 3건은 `prisma` CLI(개발 의존성)의 설정 로더 쪽이라 런타임과 무관
- 스키마 = `docs/server/database.md` ERD 그대로 + 첫 마이그레이션 `20261209000000_init`(맨 앞에 `CREATE EXTENSION citext`). `prisma migrate diff`로 DB와 스키마 차이 0 확인
- 세션(`src/session/`): 토큰 43자, DB엔 `sha256(토큰+SESSION_PEPPER)` hex, 90일, `last_used_at`에서 하루 지나야 연장, 만료 행은 확인 때 삭제
- HTTP 바닥(`src/common/setup.ts`, main·테스트 공용): trust proxy 1, CORS(웹·`*.`프리뷰·개발만 localhost), 본문 1MB(초과 413 `too_large`, 깨진 JSON 400), 모든 오류 `{error:{code}}`(500만 로그), 속도 제한 전역 60/분·`/v1/auth/*` 20/분(+`Retry-After`)
- 모듈 자리 6개는 `api.md` 경로를 501 `not_implemented`로. Bearer 경로(`/v1/me` GET·DELETE, `/v1/auth/logout`, `/v1/sync`)엔 가드가 이미 걸려 있다
- 테스트: 단위 15개(토큰·CORS·설정·오류 매핑·zod 파이프), 통합 16개(healthz·404·501·가드 5종·만료 삭제·하루 한 번 연장·CORS 3종·413·깨진 JSON·속도 제한 2종·운영 설정에서 `/test/mailbox` 404). `node dist/main.js`로 띄워 `/healthz` 200·`/v1/sync` 401 확인

**공개 API(다음 작업이 쓰는 것)**
- `AppModule.register(cfg)` — 설정을 받아 모듈을 만든다(`cfg.nodeEnv === 'test'`일 때만 `TestingModule` 등록)
- `Config`(주입): `nodeEnv`·`isProduction`·`port`·`databaseUrl`·`sessionPepper`·`codePepper`·`webOrigin`·`apiUrl`·`rateLimit`·`mail`·`google`·`apple`(키가 다 없으면 `null` → 그 기능은 `throw new ApiError(503, 'not_configured')`)
- `Clock.now()`(주입) — 만료·제한 계산은 이것만. 테스트는 `FakeClock.advance(ms)`
- `PrismaService`(주입, `PrismaClient` 상속). 모델 `user`·`identity`·`session`·`build`·`emailCode`·`authFlow`, enum `Provider`·`Platform`(`src/db/generated/enums`)
- `SessionService.issueSession(userId, 'ios'|'android'|'web') → Session` · `authenticate(token) → {userId, sessionId} | null` · `revokeSession(sessionId)`
- `@UseGuards(SessionGuard)` + `@UserId()`·`@SessionId()` 파라미터 데코레이터
- `ApiError(status, code)` · `new ZodPipe(schema)`(실패 400 `bad_request`) · `notImplemented()`
- `AccountService.findOrCreateUser({provider, subject, email: string|null, emailVerified}) → Promise<userId>`(지금 501) · `onBeforeDelete(hook)`(훅 배열 `beforeDelete`에 쌓기만, `protected`)
- 테스트: `createTestApp({env?, clock?}) → {app, db, clock, http(), close()}` · `resetDb(t)` · `signIn(t, email?, platform?) → {token, userId, session}` · `testEnv`(속도 제한 off, 켜려면 `env: {RATE_LIMIT: 'on'}`)

**주의점**
- `@nestjs/config`는 안 넣었다 — `Config` 클래스(zod)로 충분하다. 대신 `@nestjs/testing`·`@types/express`를 넣었다
- TypeScript는 **6**이다. Nest CLI(`nest build`·`start:dev`)가 TS 7의 컴파일러 API 없이는 돌지 않는다(7.1에서 돌아온다고 한다). 웹은 계속 7
- NestJS 최신은 12지만 문서대로 11에 고정했다(11은 `legacy` 태그로 유지보수 중)
- `aliases.ts`가 아니라 **`aliases.mts`**, 스크립트도 `.mts` — `server/package.json`에 `type`이 없어(Nest 빌드가 CJS) `.ts`면 Node가 ESM 재해석 경고를 찍는다
- 생성기 옵션 `importFileExtension = "js"` 필수 — 빼면 생성 코드가 `./x.ts`를 require해서 `dist/`가 안 뜬다
- `revokeSession`은 토큰이 아니라 **세션 id**를 받는다(가드가 이미 찾아 둔 값, `@SessionId()`)
- 통합 테스트는 파일끼리 DB를 같이 써서 순서대로 돈다(`fileParallelism: false`). 각 파일은 `beforeEach(() => resetDb(t))`
- **이 맥엔 Docker가 없다**(Homebrew postgresql@14도 icu 라이브러리가 어긋나 깨져 있다). 그래서 검증은 Prisma CLI에 들어 있는 `npx prisma dev`(PGlite, wasm Postgres)를 `PG_ADMIN_URL`로 줘서 돌렸다. 진짜 PostgreSQL 17 검증은 S-08 CI(서비스 컨테이너)에서 한다. 동시성(`FOR UPDATE`)을 보는 S-06 테스트는 PGlite로는 의미가 약하다 → 그 전에 Docker를 설치하는 게 좋다

**사용자가 볼 것**
- 없음. 다만 S-06·S-07 전에 **Docker Desktop(또는 OrbStack)** 설치를 권한다. 설치 뒤엔 `npm --prefix server run db:up` 한 줄로 개발 DB가 뜬다


### 2026-12-09 · S-01b 후속 — 기반 테스트를 모듈 자리에서 떼어 냄

- `test/core/http.test.ts`가 모듈 자리(501)와 `/v1/me`·`/v1/sync`·`/v1/auth/apple`에 기대고 있어서, S-02가 `/v1/me`를 채우자 깨졌다. 그대로 두면 S-03·04·05·06이 모두 이 파일을 고쳐야 해서 병렬 작업이 부딪힌다
- 테스트 파일 안의 시험용 컨트롤러(`/probe` = 가드만, `/v1/auth/probe` = 인증 속도 제한)로 바꿨다. 실제 경로는 "토큰 없으면 401"만 본다(채워져도 그대로 참)
- `createTestApp({ controllers })` 옵션 추가 — 테스트에서만 컨트롤러를 붙인다. 다른 작업도 가드·필터만 시험할 때 쓴다
- "모듈 자리는 501" 테스트는 지웠다(자리는 곧 사라진다)
