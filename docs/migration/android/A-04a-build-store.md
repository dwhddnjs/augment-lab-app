---
id: A-04a
title: 빌드 저장소
wave: W0
status: done
depends: A-02a, A-03, A-12a
owns: native/android/app/src/main/java/com/augmentlab/core/storage/, native/android/app/src/test/java/com/augmentlab/core/storage/
spec: storage.md §2, android-mapping.md
rn: src/lib/build-storage.ts, src/features/builds/hooks/use-builds.ts, scripts/check-build-storage.ts
ios: docs/migration/ios/I-04a-build-store.md
---

# A-04a 빌드 저장소

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
SavedBuild 저장·조회를 RN과 똑같은 안전장치로 옮긴다.

## 체크리스트
> iOS 체크리스트를 Kotlin 용어로 고쳐 썼다.
- [x] `SavedBuild` + 쓸 때 선택 필드 생략. **모르는 필드 보존**: 원본 JSON 필드(`extra`)를 함께 들고 있다가 쓸 때 병합한다.
- [x] `BuildHeadliner.parse`, `Builds.parse` 규칙 그대로
- [x] `generateId()`(base36 시간-랜덤 6자), ISO createdAt, 내림차순 정렬
- [x] `BuildStore`(Compose 스냅샷 상태): 캐시(null = 로드 전), `readFailed`, `readForWrite`, save·remove 낙관적 갱신 + 실패 시 롤백, reload, get
- [x] 디스크: `FileKeyValueStore(context.filesDir)`의 `builds:v1` 파일(임시 파일 → 원자적 이동)
- [x] 테스트: `check-build-storage.ts` 항목 전부(실패 주입 저장소 사용)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-04a` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-04a-build-store.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · A-04a 완료
- **브랜치**: `native/A-12a`(#145) 위에 쌓았다. `BuildHeadliner.skills`가 `SkillKey`(A-12a 소유)를 쓴다 → frontmatter `depends`에 A-12a를 더했다. **#145를 먼저 머지**하면 이 PR diff가 깔끔해진다.
- **만든 API** (`core/storage/`)
  - `GameMode`(`Aram`, `.id = "aram"`), `BuildHeadliner(id, skills, stickers)` + `BuildHeadliner.parse(JsonElement?)`(RN `parseBuildHeadliner` — 라우트 파라미터·백업 복원도 이걸 쓴다)
  - `SavedBuild` + `toJson()`, `Builds.parse/stringify/sortedDesc/generateId(nowMs, rng)/isoString(ms)`
  - `FileKeyValueStore(directory)` — 키=파일, 임시 파일에 쓰고 `ATOMIC_MOVE`. 앱은 `context.filesDir`을 넘긴다(core는 Context를 모른다).
  - `BuildStore(store, now, rng)`: `builds`(null=로드 전, 스냅샷 상태)·`readFailed`·`load()`·`reload()`·`get(id)`·`save(…)`·`remove(id)`. 읽기 실패 후 쓰기는 `BuildStoreUnreadable`.
- **iOS와 다른 점**
  - 느슨한 JSON은 iOS `JSONValue` 대신 kotlinx `JsonElement`를 그대로 쓴다.
  - 쓸 때 키 순서는 스키마 순서 + 모르는 필드(iOS는 정렬 순서). 읽는 쪽은 순서를 보지 않는다.
- **테스트**: `check-build-storage.ts` 1–10 + 읽기 실패 시 쓰기 차단·모르는 필드 보존·선택 필드 생략·id/날짜 형식·파일 저장소(임시 파일 안 남음) — `BuildStoreTest` 11개 통과. `make build` 통과.
- **주의점**
  - 저장소는 동기 API다(파일이 작다). 메인 스레드에서 부른다.
  - 배열(`augmentIds`·`itemIds`) 안의 비문자 원소는 문자열만 남겨 다음 저장에서 빠진다(깨진 데이터에서만 생김, `ponytail:` 주석).
- **다음 작업이 알아야 할 것**
  - A-06a: `BuildStore(FileKeyValueStore(context.filesDir))`를 루트에서 하나 만든다.
  - A-04b(백업): 원문은 `Builds.parse`·`Builds.stringify`, 적용 후 `BuildStore.reload()`. 들여쓰기 2칸 직렬화는 A-04b가 직접(JS `JSON.stringify(x, null, 2)`와 맞춘다).
- **사용자가 볼 것**: 없음(단위 테스트로 검증).
