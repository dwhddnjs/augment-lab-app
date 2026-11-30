---
id: A-30
title: 티어리스트 탭 + TopTierSection
wave: W2
status: done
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
- [x] 검색(스크롤 시 숨김), S~D 섹션, TierMark 헤더, 2열 셀, 빈 셀 채우기, 빈 상태, footer 치환
- [x] `TopTierSection`(I-06a 스텁 채우기)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-30` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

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
- `SearchField`(iOS 26 미만 검색창 모양) — 챔피언 선택(`feature/launch`)과 같은 private 복사본. `ui/common`으로 올리면 두 곳을 지운다. 스크롤 시작 → 포커스 해제(`DragInteraction.Start`)도 같은 코드.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-30 완료
- **`TierlistScreen`** (셸이 큰 제목 "티어리스트"와 접힘을 단다)
  - 검색창은 `LazyColumn` 첫 줄이고 처음엔 그 아래(`initialFirstVisibleItemIndex = 1`)에서 시작해 숨겨 둔다 — 끌어내리면 보인다(I-41-02 교훈). 스크롤 드래그를 시작하면 키보드를 내린다(검색어는 남음).
  - 섹션: `Tierlist.sections(data.tierlist.aram) { matchName }` — 검색은 숨기기만, 빈 섹션은 뺀다.
  - 배너: `TierMark(Heading, 캡슐)` 높이 32, 좌우 16, 위 16·아래 8, 밑에 `surface.raised` 캡슐.
  - 2열 행: 덜 찬 칸은 빈 `Spacer(weight 1)`. `championsByKey`에 없는 챔피언은 건너뛴다.
  - 셀: `surface.raised` radius lg, padding 8, 46 아이콘(radius md, 티어색 테두리 1.5) + 이름(label) + 승률(accent) · 픽률(caption tertiary). 누르면 `router.presentTierlistChampion(key)`. 눌림 효과 없음(RN과 같다).
  - 빈 상태 문구, 출처 footer(`formatSource`).
- **`TopTierSection(modifier)`**: "지금 S티어"(heading, 800) + `MoreLink("티어리스트")` → `router.selectTab(Tierlist)`(기준선 정렬). S티어 가로 `LazyRow`: 56 원형 아바타 + S색 테두리 2, 칸 폭 64, gap 4. 좌우 16만큼 바깥으로 넓혀(RN 음수 margin) 화면 끝까지 간다 — 홈(A-20)은 본문 좌우 16 안에 그대로 넣으면 된다.
- **확인**: `make build` 통과. 시각 확인은 사용자 몫(아래 사용자 확인). 홈 S티어는 A-20이 넣은 뒤에 볼 수 있다.
