---
id: A-11
title: 증강 카드 프레임·타일
wave: W1
status: done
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
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-11` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 카드 3장을 RN 스크린샷과 겹쳐 보면 1px 안쪽으로 맞는다(테두리·그림자는 네 변 가장자리를 확인)
- [ ] 라이트 모드 그림자, 다크 모드 글로우
- [ ] 두 줄 한글 이름이 단어 중간("업그레이 / 드")에서 갈리지 않는다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-11-rarity-card.md`
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-06 칼바람 카드 크기: 같은 기기(iPhone 17 Pro 가로)에서 칼바람 카드가 RN보다 ≈4% 작다(폭 120 vs 125, 높이 185 vs 195 — 760px 축소 캡처 기준). `CardLayout.cardWidth` 입력(화면 크기·안전 영역)이 RN과 다른지 확인.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `ui/cards/` 2개
  - `RarityCardFrame.kt` — `CardLayout`(ASPECT 14/9, CORNER 0.07, HEIGHT_RATIO 0.56, rowPad·gap 24, `cardWidth(screenWidth, screenHeight, gap, heightRatio, count)`, `height(width)`, `shape(width)`), `CardArt(rarity, width)`, `Modifier.cardShadow(rarity, width, dark)`, `RarityCardFrame(augment, cardWidth, modifier, compact)`, Preview
  - `AugmentTile.kt` — `AugmentTile(iconPath, rarity, size, modifier, background = HeroOverlay.tileBg)`, Preview
- 검증: `make build`·`make test` 통과. `CardLayoutTest` — RN `cardWidthFor` 골든(874×402 → 144, 750×381 → 137, 폭 제한·4장), 높이 반올림.
- 주의점
  - **그림자 환산**: Compose `dropShadow`는 반경을 `BlurMaskFilter`에 그대로 넘기고 Skia가 σ = 0.57735·r + 0.5px로 바꾼다(ui-graphics 1.13 바이트코드로 확인). CSS는 σ = blur/2 → `r = (blur/2 − 0.5px) / 0.57735`. Density 블록 버전 `dropShadow(shape) { radius = … }`로 px에서 계산한다. iOS처럼 "절반"을 넣으면 Android에선 틀린다.
  - 두 겹은 `dropShadow` 두 번 — 각자 모양의 그림자라 서로 번지지 않는다(SwiftUI 체인 문제 없음).
  - **한글 단어 줄바꿈**: 이름에만 한글 음절 사이 WORD JOINER(U+2060)를 넣는다(UAX#14 LB11). `WordBreak.Phrase`는 API 33+·로케일 의존이라 쓰지 않았다. 로컬에 ICU가 없어 실행 확인은 못 했다 → 사용자 확인 항목.
  - 줄바꿈 전략 `LineBreak.Simple`(앞에서부터 채움). Compose `Text` 기본(Paragraph/HighQuality)은 줄을 고르게 맞추느라 iOS UILabel과 다른 자리에서 끊는다.
  - 이름 줄 수는 `rememberTextMeasurer`로 미리 잰다 → RN의 onTextLayout 두 번 그리기가 없다.
  - 카드 그림은 `drawable-nodpi` 309×512 — 카드 실제 픽셀과 거의 1:1이라 기본 필터로 둔다.
  - 폰트가 Roboto라 iOS(SF)와 글자 폭이 달라 설명이 잘리는 자리가 다를 수 있다(디자인 결정: 시스템 폰트).
  - `cardWidth`에는 창 전체 크기를 넣는다(I-41-06) — A-25b가 화면 크기를 잴 때 인셋을 빼지 않는다.
- 공용 API: 펜타킬 스킬 카드(A-25a)는 `CardArt(Rarity.Gold, w)` + `Modifier.cardShadow(Rarity.Gold, w, dark)`.
- 사용자가 볼 것: 위 **사용자 확인** 세 줄. Android Studio Preview `카드 3종 × 일반·compact`(라이트·다크)·`타일 3종`. 앱 화면 연결은 A-25a 이후.
