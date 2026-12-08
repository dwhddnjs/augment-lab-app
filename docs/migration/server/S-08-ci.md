---
id: S-08
title: CI — PR마다 서버·웹·iOS·Android 테스트
wave: S2
status: todo
depends: S-01
owns: .github/workflows/ci-
spec: docs/server/cicd.md
---

# S-08 CI — PR마다 서버·웹·iOS·Android 테스트

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
PR을 열면 로봇이 바뀐 쪽 테스트를 돌리고, 깨지면 머지를 막는다.

## 체크리스트
- [ ] `ci-server.yml` — PR, 경로 `server/**`. Postgres 17 서비스 컨테이너 → `npm ci` → typecheck → test:unit → test:int → Docker 빌드(push 안 함)
- [ ] `ci-web.yml` — PR, `web/**`·`data/**`. `npm ci` → typecheck → test → build → Playwright(브라우저 캐시)
- [ ] `ci-android.yml` — PR, `native/android/**`·`data/**`. JDK·Gradle 캐시 → `make -C native/android test`
- [ ] `ci-ios.yml` — PR, `native/ios/**`·`data/**`. macOS 러너 → `make -C native/ios test`(AugmentCore `swift test`만, 앱 빌드 없음)
- [ ] 공통: `permissions: contents: read`, 외부 action은 커밋 SHA 고정(주석에 버전), `concurrency`로 같은 PR 이전 실행 취소, 비밀값 사용 0, `pull_request_target` 금지
- [ ] 진행 기록에 "main 브랜치 보호에 필수 체크로 넣을 이름 4개"를 적는다(설정은 사용자, `setup-accounts.md` §6)

## 완료 기준
- [ ] 이 작업의 PR에서 4개 워크플로가 실제로 돌아 초록(경로 필터 때문에 안 도는 건 `workflow_dispatch`로 한 번씩)
- [ ] `bash docs/migration/status.sh diff S-08` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
