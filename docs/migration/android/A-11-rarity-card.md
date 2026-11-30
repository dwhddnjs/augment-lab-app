---
id: A-11
title: 증강 카드 프레임·타일
wave: W1
status: todo
depends: A-01, A-02b, A-05
owns: native/android/app/src/main/java/com/augmentlab/ui/cards/, native/android/app/src/test/java/com/augmentlab/ui/cards/
spec: design-system.md §2.6~§2.8, android-mapping.md
rn: src/components/ui/{rarity-card-frame,augment-tile,augment-image}.tsx
ios: docs/migration/ios/I-11-rarity-card.md
---

# A-11 증강 카드 프레임·타일

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
앱의 얼굴인 증강 카드를 픽셀 단위로 옮긴다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `RarityCardFrame`: 14:9, 모서리, 아트 2겹, 배치 비율, 글자 크기(일반·compact), 설명 줄 수 계산(이름 줄 수는 `TextMeasurer`로 미리 잰다), 골드 수치 강조, 그림자·글로우(라이트·다크, `dropShadow` + CSS blur 환산), 카드 텍스트 글자 크기 설정 끔(`rnText(scales = false)`)
- [x] 카드 폭 계산 헬퍼(§2.6) `CardLayout.cardWidth` + JVM 테스트(RN 골든 144·137)
- [x] `AugmentTile`
- [x] Preview: 희귀도 3종 × 라이트·다크 × 일반·compact

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-11` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 카드 3장을 RN 스크린샷과 겹쳐 보면 1px 안쪽으로 맞는다(테두리·그림자는 네 변 가장자리를 확인)
- [ ] 라이트 모드 그림자, 다크 모드 글로우

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-11-rarity-card.md`
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-06 칼바람 카드 크기: 같은 기기(iPhone 17 Pro 가로)에서 칼바람 카드가 RN보다 ≈4% 작다(폭 120 vs 125, 높이 185 vs 195 — 760px 축소 캡처 기준). `CardLayout.cardWidth` 입력(화면 크기·안전 영역)이 RN과 다른지 확인.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
