# 서버 — 큰 틀과 서버에서 다른 점

계정(이메일·구글·애플) 하나로 웹·앱이 같은 칼바람 빌드를 보고, 패치 데이터는 앱 출시 없이 갱신한다.
결정 배경·조사 출처 전체: `docs/plans/2026-12-09-서버-구축.md`. 쉬운 설명서(ERD·배포·CI/CD): `docs/server/`.

## 확정 사항

| 항목 | 결정 |
|---|---|
| 스택 | NestJS 11(Express 5) · Prisma 7 · PostgreSQL 17 · TypeScript strict · Vitest(+unplugin-swc) · supertest · npm(`server/package.json` 하나) |
| 호스팅 | Oracle Cloud Always Free VM 1대(ARM) + docker compose(Caddy·API·Postgres). 플랜 B = 집 PC(같은 compose) |
| 주소 | API `https://<이름>.duckdns.org`(무료 서브도메인, 도메인 구매 안 함) · 게임 데이터 `https://augmentlab.pages.dev/data/v1/`(웹 배포에 같이 발행) |
| 로그인 | 세션 토큰 하나(Bearer, 90일, 쓸 때마다 연장). 이메일 6자리 코드 · 구글(서버 경유 PKCE) · 애플(iOS) |
| 동기화 | `POST /v1/sync` 하나 — `spec/sync.md` |
| 데이터 크론 | GitHub Actions, 라이엇 패치 일정표 기준 패치일 +1·+2·+7일 — `spec/data-release.md` §4 |
| 계약 | `spec/api.md`·`auth.md`·`sync.md`(+`sync-cases.json`)·`data-release.md`. **바꾸려면 직렬 작업으로**(병렬 작업 중엔 승격 후보) |

## 서버에서 다른 점 (세션 규칙에 더하는 것)

`docs/migration/README.md` §세션 규칙과 `web/README.md` §멀티 세션(선점·보드·자동 머지)을 그대로 따르고, 아래만 바꿔 읽는다.

- 브랜치 `server/<ID>`, 워크트리 `.claude/worktrees/<ID>`, 항상 `origin/dev`에서:
  ```bash
  git fetch -q origin && git show origin/dev:docs/migration/status.sh | bash -s origin
  git worktree add .claude/worktrees/<ID> -b server/<ID> origin/dev
  cd .claude/worktrees/<ID> && npm --prefix server ci
  ```
- **S-01이 머지되기 전에는 다른 S 작업을 시작하지 않는다**(S-00 다음 S-01이 골격·의존성·스키마를 고정한다).
- 의존성(npm 패키지)은 **S-01에서만** 추가한다. 필요하면 승격 후보.
- **DB 스키마(`server/prisma/`)는 S-01 소유**다. 바꿔야 하면 승격 후보로 적고, 사용자가 짧은 직렬 작업으로 반영한다(병렬 마이그레이션 파일이 서로 꼬이지 않게).
- `server/src/app.module.ts`·`main.ts`·`config.ts`는 S-01 소유. 각 모듈은 S-01이 자리(501을 돌려주는 스텁)와 등록을 끝내 두므로 모듈 작업은 자기 폴더만 채운다.
- 명령(워크트리 안에서):
  ```bash
  npm --prefix server run db:up       # 공용 Postgres 컨테이너(compose 프로젝트 aal-dev) — 이미 떠 있으면 그대로
  npm --prefix server run test:unit   # DB 없이
  npm --prefix server run test:int    # 워크트리 전용 DB aal_<slot>_test 를 만들고 마이그레이션 후 실행
  npm --prefix server test            # 둘 다
  npm --prefix server run start:dev   # 포트는 워크트리마다 다름(server/aliases.mts, 출력에 주소)
  ```
- Docker가 없으면 `npx prisma dev -d -n <이름>`(PGlite)이 준 주소를 `PG_ADMIN_URL`로 넘겨 `test:int`를 돌린다. 진짜 Postgres 17 확인은 CI.
- Postgres 컨테이너는 모든 워크트리가 같이 쓴다. **DB 이름만 워크트리별**(`aal_<slot>`·`aal_<slot>_test`). `docker compose down -v`처럼 공용 볼륨을 지우는 명령은 쓰지 않는다.
- 비밀값은 `server/.env`(git 무시)에만. 테스트는 비밀값 없이 돈다(가짜 키·테스트 메일함).
- 로그에 이메일·코드·토큰을 찍지 않는다(공개 저장소의 CI 로그도 공개다).
- 끝: `typecheck`·`test`(단위+통합) 통과 + `status.sh diff <ID>` → PR → 머지(웹과 같은 자동 머지 규칙).

## 작업 표

| 트랙 | 작업 |
|---|---|
| 계약 | **S-00**(이 문서·spec·작업 파일·설명서, 코드 없음) |
| 서버 | S-01 골격 → S-02 계정 → S-03 이메일 코드 · S-04 구글 · S-05 애플 / S-06 동기화 |
| 운영 | S-07 Docker·compose·Caddy·백업 · S-08 CI · S-09 CD · S-10 데이터 크론 · S-11 e2e |
| 클라이언트 | I-70~73 · A-70~73 · W-70~73 (기반 → 로그인 · 동기화 · 원격 데이터) |
| 마무리 | **S-50** 첫 배포·첫 발행·스토어 준비(직렬, 사용자와 함께) |

```
S-00 ─┬─ S-01 ─┬─ S-02 ─┬─ S-03 ─┐
      │        │        ├─ S-04  │
      │        │        └─ S-05  │
      │        ├─ S-06 ──────────┼──── S-11 ── S-50
      │        ├─ S-07 ─┐        │      ▲        ▲
      │        └─ S-08 ─┴─ S-09 ─┴─ S-10 ────────┤
      ├─ W-73 ─────────────┘                     │
      ├─ I-70 ─ I-71 · I-72 · I-73               │
      ├─ A-70 ─ A-71 · A-72 · A-73               │
      └─ W-70 ─ W-71 · W-72 ──────────▶ S-11     │
```
S-00 직후 시작가능: S-01, W-73, I-70, A-70, W-70. 동시 세션은 2~3개(한도 공유).

## 클라이언트 작업의 스텁 계약 (X-70이 만들고 X-71·72·73이 채운다)

X-70은 앱 셸 공용 파일(앱 진입점·라우터·마이페이지)에 연결 지점을 **동작하는 최소 구현**으로 박아 둔다. 이후 그 파일들은 다시 안 건드린다.

| 스텁 | 시그니처(요지) | 채우는 작업 |
|---|---|---|
| `AccountStore` | 상태 `signedOut \| signedIn(user:{id,email})`, `token`, `signIn(session)`, `signOut()`, `deleteAccount()` | X-70이 완성 |
| `ApiClient` | `request(method, path, body?) → JSON`, Bearer 자동, 401이면 `AccountStore.signOut(local:true)` | X-70이 완성 |
| `AccountSection`(마이페이지에 들어가는 뷰) | 로그인 안 됨: "로그인" 행 / 됨: 이메일·로그아웃·계정 삭제 | X-71 |
| `SyncService` | `start()`, `onBuildsChanged()`, `onForeground()`, `onBackground()`, `flush() async`, `reset()` — 스텁은 아무것도 안 함 | X-72 |
| `DataRelease.load(locale) → GameData?` | 받아 둔 릴리스가 있으면 그 데이터, 없으면 `nil`(→ 번들) — 스텁은 항상 `nil` | X-73 |
| `DataUpdater` | `start()`, `onForeground()` — 스텁은 아무것도 안 함 | X-73 |

플랫폼별 이름·위치는 각 X-70 작업 파일. 시그니처를 바꿔야 하면 바꾸지 말고 승격 후보.
