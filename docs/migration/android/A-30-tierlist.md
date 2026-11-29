---
id: A-30
title: 티어리스트 탭 + TopTierSection
wave: W2
status: todo
depends: A-02d, A-06a, A-15
owns: native/android/app/src/main/java/com/augmentlab/feature/tierlist/list/
spec: tierlist.md §1, android-mapping.md
rn: src/features/tierlist/screens/tierlist-screen.tsx, src/features/tierlist/components/{tierlist-champion-cell,top-tier-section}.tsx, src/features/tierlist/hooks/use-tier-colors.ts
ios: docs/migration/ios/I-30-tierlist.md
---

# A-30 티어리스트 탭 + TopTierSection

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
티어리스트 탭과 홈에 끼우는 S티어 조각을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] 검색(스크롤 시 숨김), S~D 섹션, TierMark 헤더, 2열 셀, 빈 셀 채우기, 빈 상태, footer 치환
- [ ] `TopTierSection`(I-06a 스텁 채우기)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-30` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 검색해도 티어가 바뀌지 않는다
- [ ] 홈 S티어 → 챔피언 모달

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-30-tierlist.md`
- iOS 승격 후보:
  - **`CancelEmptySearchOnDrag`**: 스크롤을 시작하면 빈 검색을 끄는 modifier. I-23(`Launch/ChampionSelectScreen.swift`)에도 같은 코드가 private으로 있다. `UI/Common`으로 옮길 후보.
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-02 티어리스트 검색창 노출: 네이티브는 큰 제목 아래 검색창이 늘 보여 목록이 ≈60pt 아래에서 시작한다(RN y 0.292 → 네이티브 0.36). RN은 처음엔 숨겨 두고 끌어내려야 보인다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
