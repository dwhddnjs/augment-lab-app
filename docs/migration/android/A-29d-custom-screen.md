---
id: A-29d
title: 커스텀 화면 조립
wave: W2
status: todo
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
- [ ] 가로 준비 가드, 6.5:4.5 배치
- [ ] 헤더: X(확인), 검색 필드, `PickTargetToggle`(180ms·햅틱), ✓, ⚙
- [ ] 설정 서랍(스와이프 끔): 빠른 모드, 정렬
- [ ] 저장(검증 알림 → `openBuild`)
- [ ] 스텁의 임시 버튼 제거

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-29d` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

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

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
