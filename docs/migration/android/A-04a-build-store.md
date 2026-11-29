---
id: A-04a
title: 빌드 저장소
wave: W0
status: todo
depends: A-02a, A-03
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
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] `SavedBuild` + 쓸 때 선택 필드 생략. **모르는 필드 보존**: 원본 JSON 딕셔너리를 함께 들고 있다가 쓸 때 병합한다.
- [ ] `parseBuildHeadliner`, `parseBuilds` 규칙 그대로
- [ ] `generateId()`(base36 시간-랜덤 6자), ISO createdAt, 내림차순 정렬
- [ ] `@Observable BuildStore`: 캐시(null = 로드 전), `readFailed`, `readForWrite`, save·remove 낙관적 갱신 + 실패 시 롤백, reload, get
- [ ] 디스크: 앱 지원 폴더의 `builds:v1` 파일(원자적 쓰기)
- [ ] 테스트: `check-build-storage.ts` 항목 전부(실패 주입 저장소 사용)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `make -C native/android test` 통과
- [ ] `bash docs/migration/status.sh diff A-04a` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-04a-build-store.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
