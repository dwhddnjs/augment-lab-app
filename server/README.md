# 증강연구소 서버

NestJS 11 + Prisma 7 + PostgreSQL 17. 로그인·계정·빌드 동기화만 한다(게임 데이터는 웹 배포에 정적으로 발행).
작업 규칙: `docs/migration/server/README.md` · 계약: `docs/migration/spec/api.md`·`auth.md`·`sync.md` · 설명서: `docs/server/`

```bash
npm --prefix server ci              # 처음 한 번(설치 후 Prisma 클라이언트를 자동 생성)
npm --prefix server run db:up       # 공용 Postgres(Docker, 프로젝트 aal-dev) + 이 워크트리 DB aal_<slot> + 마이그레이션 + .env
npm --prefix server run start:dev   # http://localhost:<4000+slot> — 주소는 출력에
npm --prefix server run typecheck
npm --prefix server run test:unit   # DB 없이(src/**/*.test.ts)
npm --prefix server run test:int    # 테스트 DB aal_<slot>_test를 만들고 마이그레이션 후(test/**/*.test.ts)
npm --prefix server test            # 둘 다
npm --prefix server run build       # dist/ (SWC)
```

- Docker가 없으면 다른 Postgres 관리 주소를 `PG_ADMIN_URL`로 준다(예: `npx prisma dev`가 알려 주는 주소). `db:up`·`test:int` 모두 이 값을 따른다.
- 환경 변수는 `src/config.ts`가 검증한다. 메일·구글·애플 값이 없으면 그 기능만 503 `not_configured`.
- 스키마(`prisma/`)·의존성·`src/{main,app.module,config}.ts`·`src/{common,db,session,health}/`·`test/helpers/`는 S-01 소유 — 바꾸려면 승격 후보.

| 폴더 | 내용 | 채우는 작업 |
|---|---|---|
| `src/common/` | 오류 형식(`ApiError`→`{error:{code}}`)·zod 파이프·CORS·시계·HTTP 설정(`setupApp`) | S-01 |
| `src/session/` | 세션 토큰 발급·확인·연장·폐기, `SessionGuard`·`@UserId()`·`@SessionId()` | S-01 |
| `src/account/` | `findOrCreateUser`·`onBeforeDelete`·`/v1/me`·로그아웃·탈퇴 | S-02 |
| `src/email/`·`src/testing/` | 이메일 코드 로그인·테스트 메일함(NODE_ENV=test에서만 등록) | S-03 |
| `src/oauth/google/` | 구글(서버 경유 PKCE·ticket) | S-04 |
| `src/oauth/apple/` | 애플 | S-05 |
| `src/sync/` | `POST /v1/sync` | S-06 |
