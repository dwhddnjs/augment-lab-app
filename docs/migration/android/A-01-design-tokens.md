---
id: A-01
title: 디자인 토큰·텍스트·아이콘
wave: W0
status: done
depends: A-00, A-02a
owns: native/android/app/src/main/java/com/augmentlab/ui/design/, native/android/app/src/main/java/com/augmentlab/core/design/, native/android/app/src/test/java/com/augmentlab/core/design/
spec: design-system.md §1·§2.1·§5·§8, android-mapping.md
rn: src/constants/theme.ts, src/components/themed/*, src/hooks/use-theme.ts, src/hooks/use-rarity-colors.ts
ios: docs/migration/ios/I-01-design-tokens.md
---

# A-01 디자인 토큰·텍스트·아이콘

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
theme.ts를 그대로 Kotlin(Compose)으로 옮긴다. 이후 UI 작업은 숫자·hex를 직접 쓰지 않고 이 토큰만 쓴다.

## 체크리스트
> iOS 체크리스트를 Compose 용어로 고쳐 썼다.
- [x] `Palette`(dark/light): §1.1 색 전부. 현재 모드 팔레트는 `LocalPalette`(CompositionLocal), 루트에서 `ProvidePalette`
- [x] 타이포 6종 + RN 줄높이 재현: `rnText()` TextStyle(고정 lineHeight + `LineHeightStyle` Center/Trim.None). 상속 규칙(§1.2)은 주석 + `LocalTextStyle` 기본값
- [x] Spacing, Radius(원호 — Compose엔 squircle 없음), Elevation.level1(`dropShadow`)
- [x] 희귀도·티어(+light), HeroOverlay, AugmentCardColors, HeadlinerColors, StageAlpha, StatTextColors, SkillCardColors, Brand
- [x] hex 알파 접미사 헬퍼 (`"#E83850".alpha("4D")`), `hairline()` = 물리 1px
- [x] `Icon` 헬퍼: `Icon(Sf(name) / Mci(name) / Mi(name), size)`. glyphmap JSON으로 코드포인트를 찾는다
- [x] ThemedText / ThemedView 대응: `rnText()` + `ProvidePalette`의 `LocalContentColor`·`LocalTextStyle`, `Modifier.surfaceBackground { raised }`
- [x] 토큰 스와치 Preview 1개 (`ui/design/TokenPreview.kt`, 다크·라이트)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-01` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] (선택) Android Studio Preview에서 `ui/design/TokenPreview.kt`의 스와치 색이 `theme.ts`와 같다
- [ ] (선택) 같은 문구를 RN과 나란히 놓았을 때 글자 줄높이·굵기가 같다(`rnText`)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-01-design-tokens.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · A-01 완료
- **만든 API** (다음 UI 작업용, 패키지 `com.augmentlab.ui.design`)
  - **색**: `"#RRGGBB".toColor()`(오타면 바로 터진다), `"#E83850".alpha(StageAlpha.GLOW)` — RN `color + "4D"`
  - **팔레트**: `Palette.Dark/Light/of(dark)` — iOS와 같은 필드. 화면에서는 `LocalPalette.current`. 모드 판단은 `palette.isDark`
    - `ProvidePalette(dark) { }` — 루트(A-06a)에서 건다. `LocalContentColor`=text.primary, `LocalTextStyle`=body를 함께 깔아서 `Text("…")`만 써도 RN `ThemedText` 기본값이 된다. 테마 설정(A-03)은 `dark` 인자로 넘긴다.
  - **고정 색 묶음**: `RarityColors.color(r, dark)`/`.glyph(r)`, `TierColors.color(t, dark)` + `EDGE/CENTER/BORDER`, `HeroOverlay.*`, `AugmentCardColors.darkGlow(r)`/`lightShadowHex(r)`, `HeadlinerColors[id]`, `StageAlpha.*`, `StatTextColors.color(key, dark)`, `SkillCardColors.mark(key)`, `Brand.splashBg`
  - **치수·글자**: `Spacing.*`, `Radius.*` + `Radius.shape(r)`, `BottomTabInset`, `hairline()`, `Modifier.elevationLevel1(shape)`
    - `rnText(TypeStyle.Body)` / `rnText(size, lineHeight, weight, scales)` → `TextStyle`. 카드 텍스트는 `scales = false`(dp→sp 변환이라 Android 14 비선형 배율도 되돌린다). RN 숫자 weight는 `FontWeight(600)` 그대로.
    - `Modifier.surfaceBackground { raised }`
  - **아이콘**: `Icon(Mci("refresh"), 24.dp, tint = …)`. `Sf("xmark")`는 android-mapping §3 표(`core/design/IconNames.kt`)대로 MCI로, 탭바 3개는 MI로 바뀐다. material3 `Icon`과 이름이 같지만 인자 타입이 달라 같이 import 해도 된다. 접근성 트리에서 빠진다.
- **테스트**: `RgbaTest`(파서), `IconNamesTest`(SF 매핑·희귀도 글리프 이름이 glyphmap에 다 있는지)
- **판단**: iOS처럼 쓰지 않는 토큰은 옮기지 않았다(`status.success/warning/info`, `Elevation.level2`, `scrimLight`). Kotlin 색 값은 전부 theme.ts에 있는 값인지 스크립트로 대조했다.
- **주의점**
  - 반경은 iOS squircle이 아니라 원호다(Compose에 continuous 모서리 없음). 큰 반경 카드에서 iOS와 모서리 곡선이 살짝 다르다.
  - `elevationLevel1`의 blur 4dp는 눈대중 환산이다(`ponytail:` 주석). 픽셀 비교에서 어긋나면 그 한 곳만 고친다.
- **사용자 확인**: Preview 스와치 색과 RN 나란히 놓은 줄높이·굵기(위 "사용자 확인" 두 줄)
- **확인**: `make -C native/android build` 통과, `make -C native/android test` 통과(design 테스트 3개 포함)
