---
id: A-29c
title: 커스텀 선택 패널·오버레이
wave: W2
status: done
depends: A-13, A-29a
owns: native/android/app/src/main/java/com/augmentlab/feature/custom/selected/
spec: custom.md §2, android-mapping.md
rn: src/features/custom/components/{selected-panel,selected-champion-row,pick-column,champion-change-overlay,champion-stat-overlay}.tsx
ios: docs/migration/ios/I-29c-custom-selected.md
---

# A-29c 커스텀 선택 패널·오버레이

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
오른쪽 패널과 화면 안 오버레이 2개를 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `SelectedChampionRow` + pill 3개(정보·변경·재시작 — 확인창 없음)
- [x] 5:5 두 열, 열 전환(selection 햅틱), x 배지
- [x] 드롭 강조 베일
- [x] `ChampionChangeOverlay`(100%×90%, 검색 + 그리드), `ChampionStatOverlay`(42%×90%)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-29c` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 챔피언을 바꿔도 담은 것이 남는다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-29c-custom-selected.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 만든 것(`feature/custom/selected/`):
  - `SelectedPanel(champion, picked, items, target, dropping, bottomInset, onSwitchTarget, onRemove, onRemoveItem, onShowStats, onChangeChampion, onClear)` + `SelectedChampionRow`(같은 파일).
  - `PickColumn`·`PickList`·`RemoveBadge`·`EmptyHint`·`Modifier.leftAccentBackground` (`PickColumn.kt`).
  - `ChampionChangeOverlay(selectedId, onSelect, onClose)`, `ChampionStatOverlay(champion, items, onClose)` — 화면(A-29d)이 맨 위 겹침으로 띄운다(라우트·Dialog 아님).
- 검증: `make -C native/android build` 통과.
- 주의점
  - 열 전환 햅틱 = `CLOCK_TICK`(iOS selection).
  - 제거 배지 hitSlop 10은 행 안쪽(왼쪽·아래)으로만 넓혔다 — Compose는 부모 밖 터치를 주지 않는다. 알약·✕의 hitSlop은 옮기지 않았다.
  - 오버레이 시트는 빈 곳 탭이 뒤 딤(닫기)으로 새지 않게 빈 `pointerInput`으로 막는다. 세로 인셋·ime 인셋은 쓰지 않는다(iOS와 같다).
  - 증강 정원 표시는 `CustomDraft.MAX_AUGMENTS`를 그대로 쓴다(지금 5).
- 화면 조립(A-29d)이 쓸 것: 챔피언 변경 = `draft.value = draft.value.copy(championId = id)`(담은 것 유지), `dropping` = A-29b `PickDrag.dropping`.
