---
id: A-27
title: 픽 현황 서랍
wave: W2
status: done
depends: A-11, A-12b
owns: native/android/app/src/main/java/com/augmentlab/feature/aram/drawer/
spec: aram.md §3, design-system.md §3.10, android-mapping.md
rn: src/features/aram/components/{picked-drawer,champion-summary}.tsx
ios: docs/migration/ios/I-27-picked-drawer.md
---

# A-27 픽 현황 서랍

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
오른쪽 서랍과 내용을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 서랍: 오른쪽 front, 폭 min(340, 38%), 스프링 수치, 딤 0.5, 가장자리 스와이프 규칙, 스와이프 허용 여부를 바깥에서 받음
- [x] `ChampionSummary`, `HeadlinerSummary compact`, 3열 증강 그리드(`max(6, n)` 칸, "n/6")
- [x] 라이트 모드 이름 색 규칙

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-27` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 열고 닫는 속도가 RN과 같다
- [ ] 가장자리 스와이프

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-27-picked-drawer.md`
- iOS 승격 후보:
  - `SideDrawer`(`Drawer/SideDrawer.swift`) — 커스텀 설정 서랍(I-29d)도 같은 서랍(spec §3.10, 스와이프 끔)이다. 피처끼리 참조할 수 없으니 `UI/`로 올려 같이 쓰기. 그 전까지 I-29d는 같은 코드를 자기 폴더에 둔다.
  - `WrapLayout`(`Drawer/ChampionSummary.swift`) — RN `flexWrap: wrap` 대응 Layout. 다른 화면도 필요하면 `UI/`로.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `SideDrawer`(`feature/aram/drawer/SideDrawer.kt`) — 커스텀 설정 서랍(A-29d, 스와이프 끔)도 같은 서랍. `ui/`로 올려 같이 쓰기. 그 전까지 A-29d는 같은 코드를 자기 폴더에 둔다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `feature/aram/drawer/` 3개
  - `SideDrawer(open, onOpenChange, swipeEnabled, panel = { width -> }, content)` — iOS·RN 값 그대로(폭 min(340, 0.38W), 딤 0.5×진행도·탭 닫기, 가장자리 32, 가로 5 시작/세로 5 포기, 60 또는 5+500dp/s). 스프링은 RN mass 3·k 1000·c 500을 Compose(질량 1)로 환산: `spring(dampingRatio 4.564, stiffness 333.33)`, 손 뗀 속도를 진행도/초로 넘긴다. 그릴 때 0~1 클램프.
  - 스와이프는 부모 `pointerInput` Initial 패스 — 활성화 전엔 소비하지 않아 버튼 탭을 막지 않고, 잡은 뒤엔 소비해 밑 버튼·스크롤이 취소된다. 잡는 순간 **현재 위치**에서 시작(iOS는 목표값에서 시작하던 차이 없음).
  - 열려 있으면 `BackHandler`가 서랍을 닫는다(android-mapping §6). 패널은 위아래 `safeDrawing`만 두고 오른쪽 안전 영역은 두지 않는다.
  - `PickedDrawer(picked, width, championId, headliner: BuildHeadliner?)`, `ChampionSummary(champion)`(`FlowRow`로 WrapLayout 대체).
- 검증: `make -C native/android build` 통과. Preview `서랍 — 열기·스와이프`.
- A-25b 연결: `SideDrawer(drawerOpen, { drawerOpen = it }, swipeEnabled = introDone, panel = { w -> PickedDrawer(picked, w, championId, progress.toBuildHeadliner()) }) { 화면 }`. **드래프트 나가기 `BackHandler`는 SideDrawer보다 먼저(바깥에서) 호출**해야 서랍이 열려 있을 때 뒤로가기가 서랍을 먼저 닫는다.
- 주의점
  - 스탯 칩 `minWidth 56`은 RN(Yoga border-box)대로 여백 포함이다. iOS는 `.frame(minWidth:)`가 여백 안쪽이라 72가 됐다 — iOS 쪽 차이(동일성 검수 때 확인).
  - 빈 칸 점선 dash = 선 두께 × 3(1.5 → 4.5/4.5), RN Android `CSSBackgroundDrawable`과 같다.
- 사용자가 볼 것: 아래 **사용자 확인** 두 줄.
