---
id: A-26
title: 헤드라이너 등장 연출
wave: W2
status: done
depends: A-12b
owns: native/android/app/src/main/java/com/augmentlab/feature/aram/reveal/
spec: design-system.md §3.4, android-mapping.md
rn: src/features/aram/components/headliner-reveal.tsx
ios: docs/migration/ios/I-26-headliner-reveal.md
---

# A-26 헤드라이너 등장 연출

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
드래프트 시작 연출을 수치 그대로 옮긴다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 무대, wash, 로고(+aura, heartsteel 0.78), 세로선, 문구 3줄 지연
- [x] 2600ms 자동 닫기, 탭으로 건너뛰기, 300ms 페이드 → `onDone`
- [x] Reduce Motion 무시

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-26` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 13종 모두 RN과 같은 타이밍으로 나타난다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-26-headliner-reveal.md`
- iOS 승격 후보:
  - Reanimated `Easing`을 그대로 쓰는 `RNEasing`(CustomAnimation, out(cubic)·inOut(quad)) + `Animation.rn(_:ms:)` — 지금 `HeadlinerReveal.swift` 안 `private`. I-25a·I-27·I-06c 연출도 같은 이징을 쓰니 `Design/`(I-01 소유)로 승격 후보. 그 전에 다른 피처가 따로 만들면 이름이 겹치지 않게 `private`로 둘 것.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 이징·배율 무시는 A-25a의 `feature/aram/cards` `RnEasing`·`RealTime`(internal)을 그대로 import했다(같은 칼바람 피처). A-27·A-06c도 쓰면 `ui/design`으로 올린다.
- 한글 단어 줄바꿈(WORD JOINER) 세 번째 사본(`keepHangulWords`, private) → 공용 헬퍼로.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `feature/aram/reveal/HeadlinerReveal.kt` — `HeadlinerReveal(id: HeadlinerId, onDone, modifier)` + Preview(13종 차례로, 가로 874×402).
  - 무대 `cardBase`, wash(타원 70%×90% at 28% 0%, C38→C00, 700ms 페이드 inOut quad), 로고 260×180(0→1 · 1.08→1, delay 120, 620ms out cubic) + aura 460(C47·C14 42%·C00 70%, farthest-corner), heartsteel 0.78, 세로선 2×hairline × 148(C80, opacity·scaleY, delay 460, 420ms), 문구 3줄(−12→0 + opacity, 420ms, delay 560/620/700)
  - 2600ms 자동 닫기, 탭 건너뛰기, 300ms 페이드(inOut quad) 뒤 타이머로 `onDone`
- 검증: `make build`·`make test` 통과.
- 주의점
  - 타원 wash: Compose 방사 그라데이션은 원뿐이라 `RadialGradientShader`(반지름 = 세로 90%)에 x만 rx/ry배 하는 로컬 행렬을 걸었다(중심 기준) — CSS 타원과 같은 모양.
  - aura는 CSS `circle` 기본 크기 farthest-corner = 정사각 460의 반대각선(≈325)을 100%로 잡는다.
  - 이름은 `BasicText(autoSize = StepBased)`로 한 줄에 맞게 줄인다(RN `adjustsFontSizeToFit`). 설명은 한글 어절 줄바꿈(WORD JOINER) + `LineBreak.Simple`, 최대 3줄.
  - 모든 애니메이션 `withContext(RealTime)` — 시스템 배율·"애니메이션 삭제" 무시(spec: ReduceMotion 무시).
  - 화면에서 빠지면 LaunchedEffect가 취소돼 `onDone`이 안 불린다. A-25b는 등장 연출이 끝난(`onDone`) 뒤 카드를 그린다.
  - 접근성: 무대 전체가 버튼 하나, 이름 "이름. 설명"(RN과 같다).
- 사용자가 볼 것: 위 **사용자 확인**. Preview `헤드라이너 등장 13종`(인터랙티브: 끝나면 다음 헤드라이너, 탭하면 바로 닫힘).
