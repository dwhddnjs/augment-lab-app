---
id: A-23
title: 모드 선택·챔피언 선택
wave: W2
status: todo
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
- [ ] 모드 선택 오버레이: 딤, 버튼 2개 시차 등장, 오버레이를 교체하며 시트 열기
- [ ] 챔피언 선택: 검색(초성), 스크롤 시 검색 취소·키보드 내림, 역할 칩(재탭 해제), 4열 그리드, ✓ 비활성 40%
- [ ] 시작: 연타 가드 → `Router.startDraft`
- [ ] 진입 시 챔피언·역할 아이콘 prefetch

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-23` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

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

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
