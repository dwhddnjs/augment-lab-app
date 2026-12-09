---
id: A-72
title: Android 빌드 동기화
wave: C1
status: done
depends: A-70
owns: native/android/app/src/main/java/com/augmentlab/core/sync/, native/android/app/src/test/java/com/augmentlab/core/sync/, native/android/app/src/main/java/com/augmentlab/core/storage/BuildStore.kt, native/android/app/src/test/java/com/augmentlab/core/storage/, native/android/app/src/main/java/com/augmentlab/infra/sync/, native/android/app/src/main/java/com/augmentlab/feature/datamanage/
spec: sync.md 전체, sync-cases.json, storage.md §2.3
app: I-72, W-72
---

# A-72 Android 빌드 동기화

> 시작 전에 `docs/migration/README.md` §세션 규칙, `spec/android-mapping.md`, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 Gradle 의존성 금지(HTTP는 `HttpURLConnection`, 브라우저는 `ACTION_VIEW` Intent).

## 목표
I-72와 같은 동작. 같은 시나리오 표로 검사한다.

## 체크리스트
- [x] `core/sync/SyncLogic.kt` — `prepareSync`·`applySync`, `SyncState`(@Serializable)
- [x] JVM 테스트: `docs/migration/spec/sync-cases.json`을 저장소 경로로 읽어 20개 전부
- [x] `BuildStore.kt` — `corrupt` 노출, `merge(puts, dels)`(기존 쓰기·롤백 경로), 테스트 추가
- [x] `infra/sync/SyncService.kt` — 스텁 채우기: `snapshotFlow`/`StateFlow`로 변경 감지 + 2초 디바운스, 한 번에 하나(Mutex), 포그라운드 30초, `onStop`에서 보낼 게 있으면 앱 스코프 코루틴으로 끝까지, 적용 순서·reset·429는 I-72와 같다
- [x] `feature/datamanage/` — 로그인 중 확인 문구 추가(ko·en)

## 사용자 확인
- [ ] 웹 ↔ Android 저장·삭제가 서로 보인다

## 완료 기준
- [x] `make -C native/android build && make -C native/android test` 통과(에뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko = …, en = …)`, 색·간격은 `ui/design` 토큰만
- [x] `bash docs/migration/status.sh diff A-72` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 순수 함수·merge·SyncService·데이터 관리 문구

**한 일**
- `core/sync/SyncLogic.kt`: `SyncState`(@Serializable, `encode`/`decode` — 깨지면 null), `SyncRequest.toJson()`(빌드 원문 그대로, `more`는 안 보냄), `SyncResponse.parse`(모양이 틀리면 null), `prepareSync`·`applySync`(웹 `core/sync/sync.ts`와 같은 규칙)
- `BuildStore`: `corrupt`(원문이 있는데 JSON 배열이 아님. `""`·`"[]"`는 아님, 쓰기 성공하면 풀림), `merge(puts, dels)` — id·createdAt 그대로, 있으면 건너뜀, 최신순, `readForWrite`·`commit`(롤백) 그대로. 바뀔 게 없으면 안 쓴다
- `infra/sync/SyncService.kt`: 로그인(사용자 id가 바뀔 때)마다 바로 / `snapshotFlow { builds.builds }` 변화 → 2초 디바운스 / `onStart` 마지막 실행 30초 뒤면 / `onStop` 보낼 게 있으면 디바운스 없이 바로. 메인 스레드 `MainScope`(앱 스코프라 onStop 뒤에도 끝까지). 한 번에 하나(도는 중 계기 → 끝나고 한 번 더), `again`이면 최대 20번. 429 → `Retry-After`(없으면 60초)까지 계기 무시. 요청 도중 로그아웃·계정이 바뀌면 응답을 버린다. 적용 순서 = `merge` 먼저 → `sync:state` 나중(merge 실패면 기록 안 씀). 직접 merge한 목록 변화로는 다시 보내지 않는다
- `feature/datamanage/`: 로그인 중이면 복원·초기화 확인 문구 뒤에 "로그인 중이라 계정의 모든 기기에 적용됩니다."(ko·en). `Backup.KEYS`는 `session`·`sync:state`를 안 지우므로 초기화·복원으로 사라진 빌드가 dels로 퍼진다

**테스트**
- `SyncLogicTest`: `docs/migration/spec/sync-cases.json`을 저장소 경로로 읽어 prepare 8 + apply 12 = 20개 전부. 응답은 서버 JSON 모양으로 만들어 `SyncResponse.parse`까지 거친다. + 상태 왕복·요청 본문·깨진 응답
- `BuildStoreMergeTest` 6개: id·날짜 유지·정렬·중복, 바뀔 게 없으면 안 씀, 쓰기 실패 롤백, 못 읽으면 거부, corrupt 판정 5종, merge가 corrupt를 고침
- `make -C native/android build`·`test` 통과(145개). 에뮬레이터는 안 띄웠다(사용자가 본다)

**주의점**
- `readFailed`면 동기화를 건너뛸 뿐 다시 읽지 않는다(다시 읽으면 목록 변화 → 디바운스 → 또 읽기 고리). 다음 쓰기의 `readForWrite`가 다시 읽는다
- `SyncService.reset()`은 남겨 두었지만 지금은 `AccountStore`가 로그아웃·401·탈퇴 때 같은 키를 지운다

**사용자가 볼 것**
- 서버 주소(S-50)가 생긴 뒤 웹 ↔ Android에서 저장·삭제가 서로 보이는지(디버그 빌드는 `-PapiUrl=http://10.0.2.2:<포트>`로 로컬 서버)

