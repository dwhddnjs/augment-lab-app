---
id: A-10
title: 표면·버튼 (glass 폴백)
wave: W1
status: done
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
- [x] `GlassSurface`(단색 `surface.raised` + 클립, `edge`면 hairline — Android는 26 미만 폴백 기준)
- [x] `GlassButton`(아이콘·라벨, tint, destructive, §2.4 폴백)
- [x] Preview: 다크 / 라이트 비교

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-10` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 에뮬레이터(다크·라이트)에서 X·✓·목록 버튼 모양이 RN iOS 26 미만 폴백(iOS 18 시뮬레이터)과 같다 — 44 원, hairline 테두리, 그림자, 눌림 시 0.7로 흐려짐

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-10-glass.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- (의존성) `GlassSurface` 뒤 배경 블러: Compose에는 뒤를 흐리는 기본 API가 없다(`RenderEffect`는 자기 내용만 흐림 — mapping §4의 "API 31+ 블러"는 라이브러리 없이 안 된다). 필요하면 Haze 같은 라이브러리 추가를 합의할 것. 지금은 단색.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-10 완료
- **만든 API** (`ui/surface/`)
  - `GlassSurface(modifier, shape, edge) { … }` — 단색 `surface.raised` + 클립, `edge`면 hairline `border.default`
  - `GlassButton(onClick, modifier, label?, icon?, tint: Boolean, destructive, contentDescription?)` — 라벨 없으면 44 원, 있으면 캡슐(padding 8/16). 아이콘 MCI 22. `tint`는 RN처럼 "강조 여부"만 본다(채운 accent). iOS SF 이름은 `Sf("xmark")`로 넘겨도 된다
  - `PressedOpacity`(§3.11 표 7개 상수) + `Modifier.pressable(opacity, enabled, role, onClickLabel, onClick)` — 물결 없이 눌림 opacity. **다른 화면도 이걸 쓴다**(빌드 카드 0.92, 리스트 행 0.6 등)
- **hitSlop 8**: 레이아웃은 그대로 두고 `LocalViewConfiguration.minimumTouchTargetSize`를 60×60으로 올려 히트 테스트만 넓혔다. 캡슐은 가로가 60보다 길면 가로로는 안 넓어진다(세로는 넓어짐).
- **그림자**: A-01 `elevationLevel1`(눈대중 4dp 블러) 재사용.
- **확인**: `make build` 통과. 시각 확인은 사용자 몫(아래 사용자 확인). Preview는 `Glass.kt`의 다크·라이트.
