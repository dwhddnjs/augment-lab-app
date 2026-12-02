---
id: A-29d
title: 커스텀 화면 조립
wave: W2
status: done
depends: A-06b, A-10, A-29b, A-29c
owns: native/android/app/src/main/java/com/augmentlab/feature/custom/screen/
spec: custom.md §1·§2, design-system.md §3.6, android-mapping.md
rn: src/features/custom/screens/custom-screen.tsx, src/features/custom/components/{augment-search-field,pick-target-toggle,custom-settings-drawer}.tsx
ios: docs/migration/ios/I-29d-custom-screen.md
---

# A-29d 커스텀 화면 조립

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
커스텀을 완성한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 가로 준비 가드, 6.5:4.5 배치
- [x] 헤더: X(확인), 검색 필드, `PickTargetToggle`(180ms·햅틱), ✓, ⚙
- [x] 설정 서랍(스와이프 끔): 빠른 모드, 정렬
- [x] 저장(검증 알림 → `openBuild`)
- [x] 스텁의 임시 버튼 제거

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-29d` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 증강 1개 담고 저장 → 최근 빌드 맨 앞
- [ ] 토글 노브 움직임
- [ ] 드래그 중 서랍이 열리지 않는다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-29d-custom-screen.md`
- iOS 승격 후보:
  - ~~`CloseDraft.confirmExit` message~~ — 5d가 #97(e753d43)에 추가해서 반영함.
  - `SideDrawer`(I-27 `Features/Aram/Drawer/`) → `UI/`. 지금은 스와이프만 뺀 복사본 `SettingsDrawer`(`Screen/CustomSettingsDrawer.swift`).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `SideDrawer`(A-27 `feature/aram/drawer/`) → `ui/`. 지금은 스와이프만 뺀 복사본 `SettingsDrawer`(`screen/CustomSettingsDrawer.kt`) — iOS와 같은 처리.
- inOutQuad 이징이 `Boot.kt`·`PickCard.kt`(RnEasing)·`CustomHeader.kt` 세 곳에 따로 있다 → `ui/design`으로.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-03 · 완료
- `screen/` 3개: `CustomScreen`(가로 준비 가드 = A-28과 같은 방식, 좌 `PickDrag.leftWidth` 실측 폭 · 우 나머지, 드롭 경계 = 본문 root x + 왼쪽 폭, 고스트·오버레이 2개, 저장), `CustomHeader`(`AugmentSearchField`·`PickTargetToggle`·가운데 묶음), `CustomSettingsDrawer`(`SettingsDrawer` 껍데기 + `CustomSettingsPanel`: Switch·SegmentedButton).
- 저장: `savePayload`가 null이면 "저장할 내용이 없어요", `store.save` 예외면 "빌드 저장에 실패했어요"(AlertDialog), 아니면 `save(..., custom = true)` → `closeDraft.openBuild(id)`. 두 번 눌림은 `saving`으로 막는다.
- 시스템 뒤로가기: 화면 = 나가기 확인(`confirmExit` + message), 서랍·오버레이가 열려 있으면 그쪽이 먼저 닫힌다(BackHandler를 뒤에 선언).
- 주의점: 검색+토글 묶음은 헤더 Box 위에 `matchParentSize`로 얹어 헤더 폭 기준 정중앙(빈 자리 탭은 밑 버튼으로 통과). 검색 폭 = min(300, 남은 폭).
- 사용자가 볼 것: 아래 **사용자 확인** 3줄 + 서랍 위쪽 여백(iOS insetGrouped 첫 섹션 여백을 눈대중 24+16으로 잡음).

