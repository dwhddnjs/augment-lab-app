---
id: A-14
title: 빌드 카드 공용
wave: W1
status: todo
depends: A-01, A-04a, A-05, A-11, A-12b
owns: native/android/app/src/main/java/com/augmentlab/ui/builds/
spec: home-builds.md §2, design-system.md §4, android-mapping.md
rn: src/features/builds/components/build-card.tsx, src/features/builds/hooks/use-confirm-delete.ts, src/features/builds/utils/date.ts
ios: docs/migration/ios/I-14-build-card.md
---

# A-14 빌드 카드 공용

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
홈과 내 빌드가 함께 쓰는 빌드 카드를 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] `BuildCard`(scrim 2종, 커스텀 accent, 눌림 0.92, 글로우 근사)
- [ ] 삭제 확인 알림 헬퍼
- [ ] `dayLabel`, `isWithinWeek`(로컬 자정 기준)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-14` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 카드를 RN과 나란히 비교(라이트·다크)
- [ ] 글로우(음수 spread 근사)가 눈에 띄게 다르지 않다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-14-build-card.md`
- iOS 승격 후보:
  - `BuildDate.dayLabel`·`isWithinWeek`는 순수 로직인데 owns가 앱 타깃(`UI/Builds/`)뿐이라 여기 뒀다. AugmentCore로 옮기면 `swift test`로 RN 골든 값 테스트를 붙일 수 있다(지금은 테스트 없음).
  - 의존 목록에 없는 I-11(`AugmentTile`)을 RN처럼 그대로 쓴다 → `depends`에 I-11 추가 필요(작업 파일 frontmatter는 상태판이 읽으니 사용자가 반영).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
