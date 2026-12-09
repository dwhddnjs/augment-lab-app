---
id: S-08
title: CI — PR마다 서버·웹·iOS·Android 테스트
wave: S2
status: done
depends: S-01
owns: .github/workflows/ci-
spec: docs/server/cicd.md
---

# S-08 CI — PR마다 서버·웹·iOS·Android 테스트

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
PR을 열면 로봇이 바뀐 쪽 테스트를 돌리고, 깨지면 머지를 막는다.

## 체크리스트
- [x] `ci-server.yml` — PR, 경로 `server/**`. Postgres 17 서비스 컨테이너 → `npm ci` → typecheck → test:unit → test:int → Docker 빌드(push 안 함)
- [x] `ci-web.yml` — PR, `web/**`·`data/**`. `npm ci` → typecheck → test → build → Playwright(브라우저 캐시)
- [x] `ci-android.yml` — PR, `native/android/**`·`data/**`. JDK·Gradle 캐시 → `make -C native/android test`
- [x] `ci-ios.yml` — PR, `native/ios/**`·`data/**`. macOS 러너 → `make -C native/ios test`(AugmentCore `swift test`만, 앱 빌드 없음)
- [x] 공통: `permissions: contents: read`, 외부 action은 커밋 SHA 고정(주석에 버전), `concurrency`로 같은 PR 이전 실행 취소, 비밀값 사용 0, `pull_request_target` 금지
- [x] 진행 기록에 "main 브랜치 보호에 필수 체크로 넣을 이름 4개"를 적는다(설정은 사용자, `setup-accounts.md` §6)

## 완료 기준
- [x] 이 작업의 PR에서 4개 워크플로가 실제로 돌아 초록(경로 필터 때문에 안 도는 건 `workflow_dispatch`로 한 번씩)
- [x] `bash docs/migration/status.sh diff S-08` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · CI 4개

**한 일**
- `.github/workflows/ci-{server,web,android,ios}.yml`. 트리거는 `pull_request`(경로 필터 + 자기 워크플로 파일) + `workflow_dispatch`
- 서버: `postgres:17` 서비스 컨테이너를 `PG_ADMIN_URL`로 넘긴다 → 테스트 헬퍼가 `aal_<slot>_test`를 만들고 마이그레이션. Docker 빌드는 `server/Dockerfile`이 생기면(S-07) 자동으로 켜진다
- 웹: 웹 빌드가 복사하는 Android `res/drawable-nodpi`·`res/font`·`assets/glyphmaps`도 경로에 넣었다. Playwright는 chromium·webkit(아이폰 프로젝트)만 설치, `~/.cache/ms-playwright`를 lock 해시로 캐시
- Android: temurin 17 + `gradle/actions/setup-gradle`(PR에선 캐시 읽기만). iOS: `macos-15` 기본 Xcode로 `swift test`
- 외부 action SHA: checkout v7.0.1 `3d3c42e`, setup-node v7.2.0 `8fccf15`, setup-java v6.3.0 `d1374f8`, gradle/actions v6.4.1 `8da46b5`, cache v6.1.0 `55cc834`

**main 브랜치 보호에 넣을 필수 체크 4개**(설정은 사용자, `docs/server/setup-accounts.md` §6)
- `server` · `web` · `android` · `ios` (작업 이름이다. 워크플로마다 겹치지 않게 지었다)
- 주의: 경로 필터 때문에 **돌지 않은 체크를 필수로 걸면 그 PR은 영원히 "대기"로 남는다.** 그래서 지금은 필수로 걸지 않고, S-09(CD) 뒤 main 보호 규칙을 정할 때 같이 정한다(dev→main 승격 PR은 보통 여러 폴더를 바꿔 넷 다 돈다)

**주의점**
- 로그는 공개다. 서버 테스트는 가짜 pepper만 쓰고 비밀값을 읽지 않는다
- 경로 필터 밖 PR(문서만)에는 아무 체크도 안 돈다 — 정상

**사용자가 볼 것**
- PR 화면 아래 체크 4개가 초록인지. 빨간 게 있으면 그 체크의 "Details"에 실패한 테스트가 나온다


### 2026-12-09 · 한도 95%로 멈춤 — 머지 전 상태

- PR #286 첫 실행: `android`·`ios` 초록. `server`는 lock 파일 문제(npm 11 lock을 CI의 npm 10이 거부)로 실패 → S-01b(#287)에서 lock을 다시 만들어 고쳤고, dev를 이 브랜치에 병합해 다시 돌리는 중
- `web`은 기존 e2e 하나만 실패: `[iphone-landscape] smoke.spec.ts:37 없는 주소·모르는 로케일·없는 챔피언/증강은 404` — React #418(hydration 불일치) pageerror. 워크플로가 아니라 기존 웹 테스트의 WebKit 문제로 보인다. 재실행으로 재현되는지 확인 필요
- **다음 첫 행동**: `gh pr checks 286` → `server` 초록 확인. `web`이 또 같은 테스트로 실패하면 보드에 "웹 404 페이지 WebKit hydration #418"로 남기고(웹 쪽 후속 작업) S-08은 머지 → frontmatter `status: done` → 보드에 머지 한 줄 → 워크트리 정리 → S-02(#288)
- 재실행 결과(dev 병합 뒤): `server` **초록(PostgreSQL 17)**, `android`·`ios` 초록. `web`은 이번엔 `npm test`의 단위 테스트 하나가 5초 타임아웃(CI 러너가 느림)으로 실패 — 앞 실행과 다른 테스트다. 웹 기존 테스트가 CI 속도에서 흔들린다 → 실패한 테스트 이름을 `gh run view 48176877460 --log-failed`로 확인하고, 웹 쪽 후속(타임아웃 늘리기·WebKit 404 hydration)으로 보드에 넘길지 정한다

### 2026-12-09 · 완료 — 4개 초록

- 웹 단위 테스트 `src/core/headliners/rules.test.ts`의 통계 테스트(20만 회)가 CI 러너에서 기본 5초를 넘겨 `ci-web.yml`만 `--testTimeout=30000`. e2e는 `--retries=1`(재시도로 통과하면 로그에 flaky로 나온다)
- 세 번째 실행: `server`(PostgreSQL 17, 43초)·`web`(단위 291개 + e2e 90개, flaky 없음, 3분 22초)·`android`(2분)·`ios`(33초) 모두 초록. 첫 실행의 WebKit 404 e2e 실패(React #418)는 재현되지 않았다 — 또 나오면 웹 404 페이지 hydration 쪽을 본다

