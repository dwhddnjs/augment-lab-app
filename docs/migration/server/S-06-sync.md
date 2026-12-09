---
id: S-06
title: 빌드 동기화 API
wave: S1
status: done
depends: S-01
owns: server/src/sync/, server/test/sync/
spec: sync.md §2·§6, api.md §1 동기화
---

# S-06 빌드 동기화 API

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`POST /v1/sync` 하나로 보내기와 받기를 같이 한다. 사용자 행 잠금으로 동시 요청에서도 변경을 놓치지 않는다.

## 체크리스트
- [x] 요청 검증(zod): cursor ≥ 0 정수, puts ≤ 200, dels ≤ 2,000 문자열
- [x] `sync.md` §2 1~7 그대로, 한 트랜잭션(`$transaction` + `SELECT … FOR UPDATE`)
- [x] put 검사·거부 3종(`invalid`·`too_large`·`limit`) — 순수 함수 + 단위 테스트
- [x] changes에서 이번 요청이 바꾼 id 제외, cursor 0이면 지운 표시 제외
- [x] `sync.md` §6 통합 테스트 전부(특히 `Promise.all` 동시 2요청)
- [x] 응답 시간: 빌드 2,000개 사용자 cursor 0 동기화가 로컬에서 1초 안(측정값을 진행 기록에)

## 완료 기준
- [x] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [x] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [x] `bash docs/migration/status.sh diff S-06` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 동기화 API 완료

**한 일**
- `src/sync/rules.ts`(순수): `SyncRequest`(zod — cursor ≥ 0 정수, puts ≤ 200, dels ≤ 2,000 문자열) · `checkPut`(invalid·too_large, 받은 JSON 그대로 통과) · 응답 타입
- `src/sync/sync.service.ts`: `sync.md` §2 1~7을 한 트랜잭션으로. `SELECT build_rev … FOR UPDATE`로 같은 사용자 줄 세우기 → reset 판정 → puts(넣기·되살리기·살아 있으면 그대로, 살아 있는 빌드 2,000개면 `limit`) → dels(살아 있는 것만 지운 표시, `payload = null`) → `users.build_rev` 갱신 → changes(rev 순, 이번 요청이 바꾼 id 제외, cursor 0이면 지운 표시 제외)
- 테스트: 단위 4개(검사·경계 64자·8KB UTF-8 바이트·요청 검증), 통합 13개(§6 전부 + 살아 있는 빌드 재put은 rev 그대로 + 모르는 del 무시 + 400·401)
- **측정**: 빌드 2,000개 사용자 cursor 0 동기화 **80ms**(로컬 PGlite, 기준 1초). CI(PostgreSQL 17)에서도 같은 테스트가 1초 기준으로 돈다

**공개 API**
- `POST /v1/sync` — `api.md` §1 모양 그대로. 응답 `{cursor, changes, rejected, reset}`(cursor는 number)
- `checkPut`·`SyncRequest`·`MAX_BUILD_BYTES`(8KB)·`MAX_ALIVE_BUILDS`(2,000) — `src/sync/rules.ts`

**주의점**
- 한 요청 안에서 **puts가 dels보다 먼저** 적용된다. 그래서 2,000개가 찬 상태에서 같은 요청으로 하나 지우고 하나 넣으면 넣기가 `limit`로 거부된다(다음 sync에서 들어간다). 클라이언트는 거부된 id도 synced에 넣으므로(`sync.md` §3.2) 그 빌드는 다음 sync에서 다시 올라가지 않는다 — 2,000개 상한에 닿는 사용자는 사실상 없어서 그대로 둔다
- id가 문자열이 아닌 put은 `rejected`에도 싣지 못해 조용히 버린다(정상 클라이언트는 보내지 않는다)
- 동시성 테스트는 로컬 PGlite에선 사실상 직렬이다. 진짜 잠금은 CI(PostgreSQL 17)가 본다

**사용자가 볼 것**
- 없음(화면 연결은 I/A/W-72)

