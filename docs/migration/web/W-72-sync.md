---
id: W-72
title: 웹 빌드 동기화
wave: C1
status: done
depends: W-70
owns: web/src/core/sync/, web/src/infra/sync/, web/src/infra/storage/build-store.ts, web/src/infra/storage/build-store.test.ts, web/src/features/data-manage/
spec: sync.md 전체, sync-cases.json, storage.md §2.3
app: I-72, A-72
---

# W-72 웹 빌드 동기화

> 시작 전에 `docs/migration/README.md` §세션 규칙, `docs/migration/web/README.md` §웹에서 다른 점·§멀티 세션, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `web/<ID>`. 수정은 `owns` 경로와 이 파일만 한다. 새 npm 패키지 금지.

## 목표
I-72와 같은 동작. 탭 여러 개가 겹치지 않게 한다.

## 체크리스트
- [x] `core/sync/sync.ts` — `prepareSync`·`applySync` 순수 함수
- [x] 테스트: `docs/migration/spec/sync-cases.json`(저장소 경로 import) 20개 전부
- [x] `build-store.ts` — `corrupt` 노출, `mergeBuilds(puts, dels)`(쓰기 전 재읽기·롤백 경로 그대로), 테스트 추가
- [x] `infra/sync/useSync.ts` — 스텁 채우기: 로그인 상태에서만, `navigator.locks.request('augmentlab-sync')`, 빌드 변경 2초 디바운스, `visibilitychange`(보이면 30초 규칙, 숨으면 보낼 게 있을 때 `keepalive`), `again` 연속, 429, 적용 순서(merge 먼저 → `sync:state`)
- [x] `features/data-manage/` — 로그인 중 확인 문구 추가(ko·en)

## 사용자 확인
- [ ] 탭 두 개에서 저장해도 빌드가 한 번씩만 생긴다

## 완료 기준
- [x] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [x] 화면이 있으면 dev 서버에서 데스크톱·390 폭으로 한 번 보고 진행 기록에(웹 README §웹에서 다른 점)
- [x] 사용자 노출 문구는 `L10n({ko, en})`, 색·간격은 `design/tokens.css` 변수만
- [x] `bash docs/migration/status.sh diff W-72` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help
- 한 일: `core/sync/sync.ts`(`prepareSync`·`applySync`·`parseSyncState`, 타입 `SyncState`·`SyncRequest`·`SyncResponse`) — `sync-cases.json` 20개 전부 저장소 경로로 읽어 통과. `build-store.ts`에 `corrupt`(원문이 있는데 JSON 배열이 아님)·`merge(puts, dels)`(readForWrite·commit 롤백 그대로, 바뀔 게 없으면 안 씀). `infra/sync/engine.ts`(`createSyncEngine` — 단일 실행+뒤따른 한 번으로 합침, `navigator.locks` `augmentlab-sync`, again 최대 20, 429는 Retry-After 동안 무시, merge 실패면 상태 안 씀, 응답 대기 중 로그아웃이면 안 씀) + `useSync.ts`(로그인 중에만: 로그인·마운트 즉시, 빌드 변경 2초 디바운스, 보이면 30초 규칙, 숨으면 keepalive). 데이터 관리 복원·초기화 확인 문구에 로그인 중이면 "계정의 모든 기기에 적용됩니다."
- 공개 API: `flushSync()`(W-71 로그아웃 직전), `SyncResponse` 등 타입은 `core/sync/sync.ts`
- 주의점: 빌드 변경 계기는 **보낼 게 있을 때만** 보낸다(sync가 merge하며 내는 알림·다른 탭 알림이 요청을 다시 부르지 않게). 실행기는 `list()`(캐시)를 읽는다 — `reload()`는 알림을 내 디바운스를 다시 돈다. 다른 탭의 변경은 storage 이벤트가 이미 캐시를 고친다. 30초 규칙의 기준 시각은 탭마다 따로.
- 테스트: 동기화 23(공용 20 + 3) · 실행기 9 · 저장소 +3. 전체 vitest 345 · build · e2e 94 통과.
- 화면 확인: 빌드 결과를 wrangler로 띄워 `/mypage/data` 초기화 확인창 — 데스크톱 1280·390 폭, 로그아웃이면 기존 문구, 로그인(가짜 session)이면 마지막 문장이 붙고 확인창 안에 줄바꿈으로 들어간다.
- 사용자가 볼 것: (서버 배포 뒤) 탭 두 개에서 저장 → 빌드가 한 번씩만.

