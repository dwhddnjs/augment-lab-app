---
id: A-14
title: 빌드 카드 공용
wave: W1
status: done
depends: A-01, A-04a, A-05, A-11, A-12b
owns: native/android/app/src/main/java/com/augmentlab/ui/builds/, native/android/app/src/test/java/com/augmentlab/ui/builds/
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
- [x] `BuildCard`(scrim 2종, 커스텀 accent, 눌림 0.92, 글로우 근사)
- [x] 삭제 확인 알림 헬퍼
- [x] `dayLabel`, `isWithinWeek`(로컬 자정 기준)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-14` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 카드를 RN과 나란히 비교(라이트·다크)
- [ ] 글로우(Compose `dropShadow` 음수 spread — 근사가 아니라 CSS 값 그대로)가 눈에 띄게 다르지 않다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-14-build-card.md`
- iOS 승격 후보:
  - `BuildDate.dayLabel`·`isWithinWeek`는 순수 로직인데 owns가 앱 타깃(`UI/Builds/`)뿐이라 여기 뒀다. AugmentCore로 옮기면 `swift test`로 RN 골든 값 테스트를 붙일 수 있다(지금은 테스트 없음).
  - 의존 목록에 없는 I-11(`AugmentTile`)을 RN처럼 그대로 쓴다 → `depends`에 I-11 추가 필요(작업 파일 frontmatter는 상태판이 읽으니 사용자가 반영).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- σ → Skia 마스크 반경 환산(`sigmaToMaskRadius`, `ui/builds/BuildCard.kt` private)이 `ui/cards/RarityCardFrame.kt`의 `cssBlurToMaskRadius`와 같은 식이다 → `ui/design`(A-01)으로 하나로. 그림자·글자 그림자를 쓰는 다음 작업(A-25a·A-26)도 필요하다.
- `ui/surface/Pressed.kt`의 `Modifier.pressable`에 `onLongClick`이 없어 BuildCard는 `combinedClickable` + 눌림 alpha를 직접 썼다 → `pressable(onLongClick = …)` 추가 후보(A-10 소유).

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `ui/builds/` 2개
  - `BuildCard.kt` — `BuildCard(build, width, onClick, onLongClick, modifier)`, `BUILD_CARD_ASPECT`(0.7), `ConfirmDeleteBuild(build?, onDismiss)`(Material3 AlertDialog, 삭제 = danger, 실패는 조용히), Preview(K/DA 오늘·증강 8개 → +n, 커스텀 어제, bees 다른 해, 헤드라이너 없음)
  - `BuildDate.kt` — `BuildDate.dayLabel(iso, locale, now)`·`isWithinWeek(iso, now)`(java.time, 기기 시간대 자정)
- 검증: `make build`·`make test` 통과. `BuildDateTest` — RN `date.ts`를 TZ=Asia/Seoul로 돌린 골든(오늘·어제 경계, 다른 해, 미래, 7일 경계, en).
- 주의점
  - 글로우 `0 6px 14px -8px C4D`: Compose `dropShadow`에 spread(음수)·offset이 있어 CSS 값 그대로(σ 7 → Skia 반경 환산). iOS처럼 직접 그리지 않았다. `.clip` 앞에 둬야 잘리지 않는다.
  - 글자 그림자: RN `textShadowRadius 6`(CG blur) → σ 3 → `Shadow(blurRadius = (σpx − 0.5) / 0.57735)`, offset 0(iOS 포트와 같다).
  - 눌림·길게 누르기: `combinedClickable`(물결 없음) + 눌림 alpha 0.92. 길게 누른 뒤 손을 떼도 탭이 같이 불리지 않는다(RN과 같다).
  - 챔피언 그림은 `RemoteImage`가 아니라 `AsyncImage` 직접(RN처럼 전환 0·raised 바탕 없음). 카드 바탕이 `cardBase`.
  - 윗줄은 높이 26 고정, 배지는 `requiredSize`로 위아래로 고르게 넘친다. 배지 왼쪽 맞춤은 `offset`(RN 음수 margin).
  - 접근성: 카드 전체가 챔피언 이름 하나로 읽힌다(`clearAndSetSemantics`, RN accessibilityLabel).
  - `createdAt`은 `OffsetDateTime.parse`(Z·오프셋 둘 다). 못 읽으면 빈 날짜·최근 7일 아님(RN은 "NaN.NaN").
  - 환경: `LocalGameData`·`LocalAppSettings`(카드), `LocalBuildStore`(삭제 확인) — 셸 루트가 넣는다.
- 사용자가 볼 것: 위 **사용자 확인** 두 줄. Android Studio Preview `빌드 카드`(라이트·다크는 기기 테마로).
