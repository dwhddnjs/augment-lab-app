---
id: A-26
title: 헤드라이너 등장 연출
wave: W2
status: todo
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
- [ ] 무대, wash, 로고(+aura, heartsteel 0.78), 세로선, 문구 3줄 지연
- [ ] 2600ms 자동 닫기, 탭으로 건너뛰기, 300ms 페이드 → `onDone`
- [ ] Reduce Motion 무시

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-26` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 13종 모두 RN과 같은 타이밍으로 나타난다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-26-headliner-reveal.md`
- iOS 승격 후보:
  - Reanimated `Easing`을 그대로 쓰는 `RNEasing`(CustomAnimation, out(cubic)·inOut(quad)) + `Animation.rn(_:ms:)` — 지금 `HeadlinerReveal.swift` 안 `private`. I-25a·I-27·I-06c 연출도 같은 이징을 쓰니 `Design/`(I-01 소유)로 승격 후보. 그 전에 다른 피처가 따로 만들면 이름이 겹치지 않게 `private`로 둘 것.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
