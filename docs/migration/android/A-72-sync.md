---
id: A-72
title: Android 빌드 동기화
wave: C1
status: todo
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
- [ ] `core/sync/SyncLogic.kt` — `prepareSync`·`applySync`, `SyncState`(@Serializable)
- [ ] JVM 테스트: `docs/migration/spec/sync-cases.json`을 저장소 경로로 읽어 20개 전부
- [ ] `BuildStore.kt` — `corrupt` 노출, `merge(puts, dels)`(기존 쓰기·롤백 경로), 테스트 추가
- [ ] `infra/sync/SyncService.kt` — 스텁 채우기: `snapshotFlow`/`StateFlow`로 변경 감지 + 2초 디바운스, 한 번에 하나(Mutex), 포그라운드 30초, `onStop`에서 보낼 게 있으면 앱 스코프 코루틴으로 끝까지, 적용 순서·reset·429는 I-72와 같다
- [ ] `feature/datamanage/` — 로그인 중 확인 문구 추가(ko·en)

## 사용자 확인
- [ ] 웹 ↔ Android 저장·삭제가 서로 보인다

## 완료 기준
- [ ] `make -C native/android build && make -C native/android test` 통과(에뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [ ] 사용자 노출 문구는 파일 상단 `L10n(ko = …, en = …)`, 색·간격은 `ui/design` 토큰만
- [ ] `bash docs/migration/status.sh diff A-72` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
