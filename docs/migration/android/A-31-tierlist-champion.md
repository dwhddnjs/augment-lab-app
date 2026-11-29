---
id: A-31
title: 티어리스트 챔피언 모달
wave: W2
status: todo
depends: A-02d, A-06a, A-11, A-15
owns: native/android/app/src/main/java/com/augmentlab/feature/tierlist/champion/
spec: tierlist.md §2, design-system.md §3.7, android-mapping.md
rn: src/features/tierlist/screens/tierlist-champion-screen.tsx, src/features/tierlist/components/*, src/features/tierlist/hooks/{use-staged-expand,use-scroll-top-anchor,use-tierlist-items}.ts
ios: docs/migration/ios/I-31-tierlist-champion.md
---

# A-31 티어리스트 챔피언 모달

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
챔피언 상세 모달을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] 헤더, 증강 그룹(6개 미리보기 → 맨 위로 스크롤 → 50ms마다 12개씩 펼치기, FadeIn 220, 다시 접기)
- [ ] 스펠 pill, 빌드 순서·상황별 아이템
- [ ] 닫기: 뒤로 갈 곳이 없으면 티어리스트 탭
- [ ] 없음 안내

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-31` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 펼치기 중 스크롤이 튀지 않는다
- [ ] 딥링크로 열고 닫기

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-31-tierlist-champion.md`
- iOS 승격 후보:
  - **`LargeTitleSize`**(화면별 큰 제목 28): I-23 `ChampionSelectScreen`과 이 화면에 같은 private 코드가 있다. `UI/Common`으로 옮긴다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
