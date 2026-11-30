---
id: A-31
title: 티어리스트 챔피언 모달
wave: W2
status: done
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
- [x] 헤더, 증강 그룹(6개 미리보기 → 맨 위로 스크롤 → 50ms마다 12개씩 펼치기, FadeIn 220, 다시 접기)
- [x] 스펠 pill, 빌드 순서·상황별 아이템
- [x] 닫기: 뒤로 갈 곳이 없으면 티어리스트 탭
- [x] 없음 안내

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-31` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 펼치기 중 스크롤이 튀지 않는다
- [ ] 딥링크로 열고 닫기

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-31-tierlist-champion.md`
- iOS 승격 후보:
  - **`LargeTitleSize`**(화면별 큰 제목 28): I-23 `ChampionSelectScreen`과 이 화면에 같은 private 코드가 있다. `UI/Common`으로 옮긴다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 큰 제목 28(`LARGE_TITLE_SIZE`) — 챔피언 선택(A-23)과 이 화면에 같은 private 값. `ui/common`으로 올린다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-31 완료
- **`TierlistChampionScreen(key)`**(셸의 전체 높이 시트): `key(key)`로 감싸 다른 챔피언으로 다시 열면 펼침·스크롤이 새로 시작한다. 위에 X 18(`text.secondary`) 고정, 큰 제목 28 "챔피언 정보"는 본문과 함께 스크롤된다. 닫기 = `router.back()`(딥링크로 열면 Router가 이미 티어리스트 탭을 골라 둔다 — 따로 분기 불필요). 챔피언·행이 없으면 "티어 정보가 없습니다".
- **헤더**: 초상화(radius lg, 티어색 1.5)는 옆 글 세 줄 높이(IntrinsicSize.Min + aspectRatio 1). TierMark 배지 26 + 이름(heading), 역할(` · `), 승률(accent) · 픽률(secondary).
- **증강**: `Tierlist.augmentGroups` 그룹마다 6개. "모든 증강 보기" → 스크롤을 0으로(제목이 스크롤 안에 있어 진짜 맨 위 — RN `useScrollTopAnchor` 의도와 같다) → limit 18 → 50ms마다 12개씩. 새 카드(인덱스 ≥ 6) 220ms 페이드, 접으면 예약 취소. 카드: AugmentTile 40(cardBase) + 하단 배지 18(sunken, 희귀도 테두리, 10/14/800), 이름 caption 2줄, 오른쪽 2.5 등급색 선. 2열은 균등(iOS와 같다).
- **아이템**: 제목 + 스펠 pill(24 아이콘 두 개 + 픽률, 스크린리더 "추천 스펠, 픽률 x" 한 묶음, 아이콘 없으면 숨김). 빌드 순서·상황별은 44 아이콘 `FlowRow`(이름은 스크린리더 라벨), 비면 숨기고 셋 다 비면 섹션째 뺀다.
- **확인**: `make build` 통과. 시각 확인은 사용자 몫. 딥링크: `adb shell am start -a android.intent.action.VIEW -d 'augmentlab://tierlist-champion-modal?key=266'`(아트록스).
