---
id: A-21
title: 내 빌드
wave: W2
status: todo
depends: A-06a, A-14
owns: native/android/app/src/main/java/com/augmentlab/feature/buildlist/
spec: home-builds.md §3, android-mapping.md
rn: src/features/builds/screens/build-list-screen.tsx, src/features/builds/components/build-filter-bar.tsx
ios: docs/migration/ios/I-21-build-list.md
---

# A-21 내 빌드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
내 빌드 목록과 필터를 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] 2열 그리드(폭 공식), 세그먼트 필터 4종(빌드 있을 때만)
- [ ] 빈 상태 2종
- [ ] 누르기·길게 눌러 삭제

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-21` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 필터 4종 결과가 RN과 같다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-21-build-list.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
