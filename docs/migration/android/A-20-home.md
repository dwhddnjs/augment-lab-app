---
id: A-20
title: 홈
wave: W2
status: done
depends: A-06a, A-12b, A-14, A-15
owns: native/android/app/src/main/java/com/augmentlab/feature/home/
spec: home-builds.md §1, android-mapping.md
rn: src/features/builds/screens/home-screen.tsx, src/features/builds/components/{start-card,empty-build-card}.tsx, src/app/(tabs)/(home)/index.tsx
ios: docs/migration/ios/I-20-home.md
---

# A-20 홈

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
홈 화면을 완성한다. TopTierSection은 스텁을 그대로 끼워 둔다(I-30이 채운다).

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] StartCard: 무대 조명 4겹, 타일 순서(`DRAFT_EVENT_IDS` → `LINEUP`), 연타 방지
- [x] 최근 빌드 캐러셀(최대 8, 폭 148), 길게 눌러 삭제, 전체 보기
- [x] EmptyBuildCard → 모드 선택
- [x] TopTierSection 자리

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-20` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 타일을 누르면 챔피언 시트가 열리고 헤드라이너가 넘어간다
- [ ] 빈 상태·빌드 있는 상태 모두 RN과 같다
- [ ] 큰 제목 접힘

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-20-home.md`
- iOS 승격 후보:
  - 없음. 눌림 0.7은 I-10의 공용 `PressedOpacityStyle`을 썼다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-20 완료
- **`HomeScreen`**(큰 제목·접힘은 셸): 세로 스크롤, 위 8·좌우 16·아래 24, 섹션 간격 28. 순서 StartCard → 최근 빌드 → `TopTierSection()`(A-30). 탭바가 본문 아래에 따로 놓여 RN `BottomTabInset`은 뺐다. 처음에 `store.load()`.
- **StartCard**: radius xxl 클립, `HeroOverlay.cardBase` + hairline `tileBorder`, 패딩 18(위 12), gap 8, 제목 16/24 800 `textPrimary`.
  - 무대 조명 4겹: CSS `radial-gradient(34% 70% at x% -14%)`를 원형 `radialGradient`(반지름 rx) + 세로 `scale(ry/rx)`로 타원 재현. x = 13·38·63·88%(JS `Math.round`), 색 = LINEUP 앞 4개 + `StageAlpha.LIGHT`.
  - 타일 96×92, radius lg, hairline, `Palette.Dark.glassFill`, 안쪽 빛 circle at 50% 30% · farthest-corner × 0.7. 로고 `small ?: res`, 폭 = min(`logoBoxHeight(id, 40)` × aspect, 84), 그림 칸 40(넘치면 위아래로). 이름 11/14 600 헤드라이너 색. 눌림 0.7(A-10 `pressable`), 접근성 "{name}(으)로 시작".
  - LINEUP = `draftEventIds`에 든 것 → 나머지(각각 등장 순서). 가로 스크롤은 카드 여백만큼 바깥으로(RN 음수 margin — `Modifier.bleed`).
  - 연타 방지: `router.sheet == null`일 때만 `presentChampionSelect(Aram, id)`(시트가 바로 세워진다 — RN focus ref와 같은 효과).
- **최근 빌드**: heading 800 + 빌드 있을 때 `MoreLink("전체 보기")` → `push(Builds)`. 최대 8개 `BuildCard(148)` 가로 스크롤(좌우 −16, 아래 −16 — 카드 글로우가 안 잘리게), 길게 누르면 `ConfirmDeleteBuild`.
- **EmptyBuildCard**: 로딩이 끝났고 빌드가 없을 때. 148 × 148/0.7, radius xl, `surface.raised`, 1dp 점선 `border.strong`(3/3), MCI plus 28 + caption 2줄, 눌림 0.7 → `router.showModeSelect()`.
- **확인**: `make build` 통과. 사용자 확인 3줄 + 무대 조명·타일 빛이 RN 캡처와 같은지.
