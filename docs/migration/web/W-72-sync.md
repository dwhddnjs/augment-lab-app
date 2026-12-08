---
id: W-72
title: 웹 빌드 동기화
wave: C1
status: todo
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
- [ ] `core/sync/sync.ts` — `prepareSync`·`applySync` 순수 함수
- [ ] 테스트: `docs/migration/spec/sync-cases.json`(저장소 경로 import) 20개 전부
- [ ] `build-store.ts` — `corrupt` 노출, `mergeBuilds(puts, dels)`(쓰기 전 재읽기·롤백 경로 그대로), 테스트 추가
- [ ] `infra/sync/useSync.ts` — 스텁 채우기: 로그인 상태에서만, `navigator.locks.request('augmentlab-sync')`, 빌드 변경 2초 디바운스, `visibilitychange`(보이면 30초 규칙, 숨으면 보낼 게 있을 때 `keepalive`), `again` 연속, 429, 적용 순서(merge 먼저 → `sync:state`)
- [ ] `features/data-manage/` — 로그인 중 확인 문구 추가(ko·en)

## 사용자 확인
- [ ] 탭 두 개에서 저장해도 빌드가 한 번씩만 생긴다

## 완료 기준
- [ ] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [ ] 화면이 있으면 dev 서버에서 데스크톱·390 폭으로 한 번 보고 진행 기록에(웹 README §웹에서 다른 점)
- [ ] 사용자 노출 문구는 `L10n({ko, en})`, 색·간격은 `design/tokens.css` 변수만
- [ ] `bash docs/migration/status.sh diff W-72` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
