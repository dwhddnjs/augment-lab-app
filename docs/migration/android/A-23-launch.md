---
id: A-23
title: 모드 선택·챔피언 선택
wave: W2
status: done
depends: A-05, A-06b
owns: native/android/app/src/main/java/com/augmentlab/feature/launch/
spec: launch.md, design-system.md §3.3, android-mapping.md
rn: src/components/navigation/mode-select-overlay.tsx, src/features/champions/**
ios: docs/migration/ios/I-23-launch.md
---

# A-23 모드 선택·챔피언 선택

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
드래프트로 들어가는 두 화면을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 모드 선택 오버레이: 딤, 버튼 2개 시차 등장, 오버레이를 교체하며 시트 열기
- [x] 챔피언 선택: 검색(초성), 스크롤 시 검색 취소·키보드 내림, 역할 칩(재탭 해제), 4열 그리드, ✓ 비활성 40%
- [x] 시작: 연타 가드 → `Router.startDraft`
- [x] 진입 시 챔피언·역할 아이콘 prefetch

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-23` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 초성 `ㅇㅌㄹㅅ` → 아트록스
- [ ] 버튼 등장 시차가 RN과 같다
- [ ] ✓ 누르면 가로 드래프트로 바로 전환된다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-23-launch.md`
- iOS 승격 후보:
  - **화면별 큰 제목 크기 `LargeTitleSize`**(`ChampionSelectScreen.swift` 안 private): 티어리스트 챔피언 모달(I-31)도 큰 제목이 28이다. 두 곳에서 쓰게 되면 `UI/Common`(I-15)으로 옮긴다.
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-03 챔피언 선택 검색창 위치·전체 필터 이름: RN은 검색창이 아래에 떠 있는 글라스 막대인데 네이티브는 제목 아래 위쪽에 있다(그리드가 ≈45pt 내려감). '전체' 필터 버튼의 VoiceOver 이름이 SF 심볼 이름('격자 2x2', 언어 무관)으로 읽힌다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 큰 제목 28(`LARGE_TITLE_SIZE`, `ChampionSelectScreen.kt` private) — 티어리스트 챔피언 모달(A-31)도 28. 두 곳에서 쓰게 되면 `ui/common`으로 올린다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-23 완료
- **`ModeSelectOverlay`**: 딤(`surface.overlay`) 누르면 `router.back()`. 원 60 · 테두리 1.5 · 다크 민트 고정, MCI 24 + caption(gap 2). 위치는 오른쪽 아래(오른쪽 22, 아래 = 내비게이션 바 + 50 + 16). 등장은 아래 +20에서 opacity와 함께 220ms out-cubic, 칼바람 0ms · 커스텀 70ms. 고르면 `router.presentChampionSelect(mode)`(오버레이를 걷고 시트). 배경 페이드 150ms는 셸 몫.
- **`ChampionSelectScreen`**(셸의 전체 높이 시트 안)
  - 헤더: X(`text.secondary`) · ✓(선택 전 `text.disabled` + 40%, 비활성). 큰 제목 28 Bold
  - 검색: iOS 26 미만 모양(둥근 `surface.sunken` 막대 + 돋보기, 글자 있으면 지우기). `matchName`(초성). 스크롤 드래그를 시작하면 포커스를 풀어 키보드를 내린다(검색어는 남는다)
  - 역할 칩: 그리드 헤더로 함께 스크롤. 전체(`view-grid`) + CDragon 역할 6개(틴트), 재탭 해제. 접근성 이름은 "전체"/역할 이름(I-41-03 교훈 — 아이콘 이름을 읽지 않게)
  - 그리드: 4열, 좌우 20, 셀 padding 4, 이미지 radius md · 테두리 1.5 → 선택 2.5 accent, 라벨 label 1줄. 정렬 `Collator`(기기에서는 ICU = RN `localeCompare`)
  - 시작: 연타 가드 → `router.startDraft(Draft.Aram(AramParams(id, headliner)) | Draft.Custom(id))`. RN `close=cut`은 필요 없다(드래프트 닫기가 시트도 함께 닫는다 — `DraftPresenter`)
  - 진입 시 챔피언 square 전부 + 역할 아이콘 6개를 Coil로 미리 받는다
- **RN과 다른 점**: iOS 큰 제목이 스크롤하면 작은 제목으로 접히고 검색창이 숨는 동작은 옮기지 않았다(제목·검색창 고정, 칩부터 스크롤). iOS 26 RN의 아래 떠 있는 검색 막대도 아니다 — Android 기준은 26 미만 디자인.
- **확인**: `make build` 통과. 시각·동작 확인은 사용자 몫(아래 사용자 확인).
