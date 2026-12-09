---
id: I-72
title: iOS 빌드 동기화
wave: C1
status: done
depends: I-70
owns: native/ios/AugmentCore/Sources/AugmentCore/Sync/, native/ios/AugmentCore/Tests/AugmentCoreTests/Sync/, native/ios/AugmentCore/Sources/AugmentCore/Storage/BuildStore.swift, native/ios/AugmentCore/Tests/AugmentCoreTests/Storage/, native/ios/AugmentLab/Infra/Sync/, native/ios/AugmentLab/Features/DataManage/
spec: sync.md 전체, sync-cases.json, storage.md §2.3
app: A-72, W-72
---

# I-72 iOS 빌드 동기화

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션의 선점·보드·자동 머지 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 SPM 의존성 금지.

## 목표
로그인한 기기끼리 빌드가 같아진다. 데이터를 잃지 않는 규칙(`sync.md` §3)이 핵심이다.

## 체크리스트
- [x] `AugmentCore/Sync/SyncLogic.swift` — `prepareSync`·`applySync` 순수 함수(`sync.md` §3.1·§3.2), `SyncState` Codable
- [x] 테스트: `docs/migration/spec/sync-cases.json`을 저장소 경로로 읽어 20개 시나리오 전부(기존 테스트가 `data/`를 읽는 방식 그대로)
- [x] `BuildStore` — `corrupt` 플래그(원문이 있는데 JSON 배열이 아님) 노출, `merge(puts:dels:)`(id·createdAt 그대로, 있으면 건너뜀, 최신순, 기존 readForWrite·commit·롤백 경로). 기존 API·테스트는 그대로. merge 테스트 추가
- [x] `Infra/Sync/SyncService.swift` — 스텁 채우기: 로그인 상태일 때만, 한 번에 하나(도는 중 계기 → 끝나고 한 번 더), 2초 디바운스(`withObservationTracking`으로 BuildStore 변경 감지), 포그라운드 30초 규칙, 백그라운드는 보낼 게 있을 때만 `beginBackgroundTask`, `again`이면 연속(최대 20), 429 `Retry-After`, 적용 순서 = merge 먼저 → `sync:state` 나중(`sync.md` §3.3), `sync:state`는 작은 값 저장소
- [x] 로그인 직후 바로 1회(AccountStore 상태 변화 감지), 로그아웃·401·탈퇴 때 `reset()` = `sync:state` 삭제(빌드는 안 지움)
- [x] `Features/DataManage/` — 로그인 중이면 복원·초기화 확인 문구에 "계정의 모든 기기에 적용됩니다"(ko·en)

## 사용자 확인
- [ ] 웹에서 저장한 빌드가 앱을 앞으로 가져오면 보인다
- [ ] 앱에서 지운 빌드가 웹에서 사라진다
- [ ] 비행기 모드에서 저장 → 켜고 앱을 다시 열면 다른 기기에 보인다

## 완료 기준
- [x] `make -C native/ios build && make -C native/ios test` 통과(시뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko:en:)`, 색·간격은 디자인 토큰만
- [x] `bash docs/migration/status.sh diff I-72` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help
- 한 일: `AugmentCore/Sync/SyncLogic.swift`(`SyncState` Codable·`parse`/`stringified`, `SyncRequest.body`(빌드 원문 그대로 JSONValue), `SyncResponse` Decodable, `SyncLogic.prepare`·`apply`) — `sync-cases.json` 20개를 `RepoData.root`로 읽어 전부 통과(케이스 이름이 테스트 인자). `BuildStore` `readFailed`를 public으로, `corrupt`(원문이 있는데 JSON 배열이 아님) 추가, `merge(puts:dels:)`(readForWrite·commit 롤백, 바뀔 게 없으면 안 씀). `SyncService` 채움: 로그인 중에만, `withObservationTracking`으로 `builds.builds`·`account.state` 관찰(로그인·다른 계정 → 바로 1회, 로그아웃 → `reset()`), 2초 디바운스(보낼 게 있을 때만), 포그라운드 30초, 백그라운드는 보낼 게 있을 때만 `beginBackgroundTask`, 한 번에 하나+뒤따른 한 번, again 최대 20, 429 Retry-After, merge 먼저 → `sync:state`(UserDefaults 문자열). 데이터 관리 복원·초기화 확인에 로그인 중이면 "계정의 모든 기기에 적용됩니다."(ko·en)
- 공개 API: `SyncService.flush()`(I-71 로그아웃 직전), `SyncLogic`·`SyncState`(AugmentCore, A-72·W-72와 같은 규칙)
- 주의점: 빌드 변경 계기는 보낼 게 없으면 요청하지 않는다 — sync 자신의 merge가 관찰을 깨워도 루프가 없다. `sync:state` 키는 `AccountStore.syncStateKey`(AccountStore.clear도 지운다). 웹 W-72와 같은 구조(engine ↔ SyncService).
- 검증: `make build` 성공, `make test` 104개 통과(동기화 6 suite 케이스 + 저장소 3 추가). 시뮬레이터는 띄우지 않음(사용자 확인 항목 그대로).
- 사용자가 볼 것: 서버 배포 뒤 사용자 확인 3줄(웹 저장 → 앱 포그라운드에 보임, 앱 삭제 → 웹에서 사라짐, 비행기 모드 저장 → 다시 열면 전달).

