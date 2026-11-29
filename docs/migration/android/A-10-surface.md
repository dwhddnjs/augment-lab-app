---
id: A-10
title: 표면·버튼 (glass 폴백)
wave: W1
status: todo
depends: A-01
owns: native/android/app/src/main/java/com/augmentlab/ui/surface/
spec: design-system.md §2.2~§2.4·§4, android-mapping.md
rn: src/components/ui/{glass-surface,glass-button,glass-button-fallback}.tsx
ios: docs/migration/ios/I-10-glass.md
---

# A-10 표면·버튼 (glass 폴백)

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
드래프트 헤더와 여러 표면이 쓰는 glass 계열을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] `GlassSurface`(26+ glass regular / 26 미만 blur 20, `edge`)
- [ ] `GlassButton`(아이콘·라벨, tint, destructive, 26+ glassEffect / 26 미만 §2.4 폴백)
- [ ] Preview: 26 / 26 미만 비교

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-10` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] iOS 26과 iOS 18 에뮬레이터에서 X·✓·목록 버튼 모양이 RN과 같다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-10-glass.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
