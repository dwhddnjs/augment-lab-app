---
id: A-13
title: 아이템 공용 UI
wave: W1
status: done
depends: A-01, A-02c, A-05
owns: native/android/app/src/main/java/com/augmentlab/ui/items/
spec: item-select.md §3, data.md §6, android-mapping.md
rn: src/features/items/components/{item-stat-panel,item-filter-bar,filter-icon}.tsx
ios: docs/migration/ios/I-13-item-ui.md
---

# A-13 아이템 공용 UI

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
아이템 화면 3곳이 쓰는 패널과 필터 바를 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `ItemStatPanel`(핵심 13 + 0이 아닌 추가 스탯, base·added·total 표시)
- [x] `ItemFilterBar`(세로 44, 탭 8, 재탭 해제)
- [x] `FilterIcon`

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-13` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 스탯 패널 숫자가 RN과 같다(같은 챔피언·아이템으로 비교)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-13-item-ui.md`
- iOS 승격 후보:
  - AugmentCore `jsToFixed`(Tierlist.swift, I-02d)·`jsNumber`(ItemStats.swift, I-02c)가 `internal`이라 앱에서 못 쓴다 → `ItemStatPanel.swift`에 `private`로 베꼈다(`ponytail:` 표시). 둘을 `public`으로 바꾸면 복사본을 지운다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-13 완료
- **만든 API** (`ui/items/`)
  - `ItemStatPanel(baseStats, itemStats: List<Map<String, Double>>, modifier)` — `GlassSurface` lg + 1dp `border.subtle`, 안쪽 패딩 8+1, 행 caption(라벨 `text.secondary` / 값 `text.primary` + accent " (+추가분)"), 공격 속도 추가분은 %
  - `ItemFilterBar(active: ItemFilter?, onChange, modifier)` + `ItemFilterBarWidth`(44) — 탭 8, 아이콘 20, 점 4, 간격 3·12, 활성/전체 재탭 → null. 접근성 이름(필터 이름)·선택 상태 붙임(시각 변화 없음)
  - `FilterIcon(filter, color, size)` — CDragon 역할 아이콘을 Coil + `ColorFilter.tint`로 한 색, 모르는 역할 MCI `sword`
- **숫자 표기**: RN `formatNumber` 그대로 — 0자리 `floor(x + 0.5)`(JS `Math.round`), 나머지 `BigDecimal` HALF_UP(정확한 십진 전개, JS `toFixed`) + `core.items.jsNumber`. Kotlin `internal`은 모듈 전체라 iOS처럼 베낄 필요 없이 core 것을 그대로 썼다.
- **hitSlop 10**: 따로 넓히지 않았다 — Compose 기본 최소 터치 크기 48dp가 아이콘(20×27)을 비슷하게 넓혀 준다.
- **확인**: `make build`·`make test` 통과. 시각·숫자 확인은 사용자 몫 — Android Studio 프리뷰 `ItemStatPanel.kt`(징크스 + 3031·3006·3046 / 가렌 빈 빌드), `ItemFilterBar.kt`(탭·재탭 해제).
