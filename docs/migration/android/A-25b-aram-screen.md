---
id: A-25b
title: 칼바람 화면 조립
wave: W2
status: done
depends: A-06b, A-10, A-24, A-25a, A-26, A-27
owns: native/android/app/src/main/java/com/augmentlab/feature/aram/screen/
spec: aram.md §1·§3, android-mapping.md
rn: src/features/aram/screens/aram-screen.tsx, src/features/aram/components/round-indicator.tsx, src/hooks/use-landscape-size.ts
ios: docs/migration/ios/I-25b-aram-screen.md
---

# A-25b 칼바람 화면 조립

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
엔진·카드·연출·서랍을 붙여 드래프트를 완성한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 파라미터 검증(헤드라이너 무작위 폴백)
- [x] 헤더: X(종료 확인), 로고 + 라운드 pill(펜타킬 "스킬 강화"), 목록 버튼
- [x] 등장 연출 → 카드 마운트, busy 가드
- [x] 마지막 라운드: 고른 카드 그대로 멈춘 채 아이템 화면으로(쌓기)
- [x] 현재 카드·펜타킬 스펠 prefetch
- [x] 스텁의 임시 버튼 제거

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-25b` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 13종 헤드라이너로 한 판씩: 라운드 수·카드 수·스티커·스킬 선택
- [ ] 리롤 1회 제한
- [ ] 종료 확인 → 홈 세로

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-25b-aram-screen.md`
- iOS 승격 후보:
  - 없음. `RoundIndicator`는 칼바람만 써서 이 폴더에 뒀다.
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-06 칼바람 카드 크기: 같은 기기(iPhone 17 Pro 가로)에서 칼바람 카드가 RN보다 ≈4% 작다(폭 120 vs 125, 높이 185 vs 195 — 760px 축소 캡처 기준). `CardLayout.cardWidth` 입력(화면 크기·안전 영역)이 RN과 다른지 확인.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `feature/aram/screen/AramScreen.kt` — 스텁을 채웠다(임시 버튼 3개 제거). `RoundIndicator`도 같은 파일(private).
  - 상태: `remember { AramDraft(data.augmentPool, params.headliner) }`(헤드라이너 null이면 엔진이 무작위) + `rememberCardPickAnim(cardCount)`. 엔진은 관찰 가능한 상태가 아니라 `reroll`·`pick`·`pickSkill` 뒤 `version++`로 다시 그린다.
  - `SideDrawer(open, swipeEnabled = introDone) { … }` + `PickedDrawer(picked, w, championId, progress.toBuildHeadliner())`
  - 헤더(좌우 32, 위아래 8): X `GlassButton` → `closeDraft.confirmExit("칼바람을 종료할까요?", 계속/종료)`, 가운데 pill(`GlassSurface` full, 24/4, label 800 "라운드"/"스킬 강화" + `RoundIndicator`), 로고는 pill 왼쪽 바깥 12(`logoBoxHeight(잉크 32)`, plain), 목록 → 서랍.
  - `HeadlinerReveal`이 덮고 `onDone` 뒤 `CardRow(topOffset = round(h × 0.07))`에 카드를 그린다. 카드 `key(roundKey, id)`(스킬은 `skill`).
  - 표식: 4라운드 뒤 kda/worlds 보너스 → `KdaBadge`/`WorldsBadge`, 아니면 슬롯 스티커 → `StickerMark`. HEARTSTEEL이면 모든 카드에 `StickerLabel`.
  - 마지막 픽: `router.pushItems(ItemSelectParams(result.picked, result.progress.toBuildHeadliner(), championId, mode))`로 쌓고 true → 카드가 고른 모습으로 멈춘다. 펜타킬 스킬은 결과의 progress에서.
  - 라운드 표시: worlds는 total 5, 그 밖 4(kda는 4/4에서 멈춘다).
  - prefetch: 현재 카드가 바뀔 때마다 `ImagePrefetch.prefetch(Cdn.augmentImageUrls(iconPath))`, 펜타킬 스펠 4개.
- 검증: `make build`·`make test` 통과.
- 주의점
  - **카드 크기(I-41-06 반영)**: `LocalWindowInfo.containerSize`(드래프트 창 전체 — 시스템 바·노치 포함)의 긴 변·짧은 변으로 잰다. 안전 영역 패딩(`safeDrawing`)은 헤더·카드 줄 배치에만 쓴다.
  - 엔진 값(`currentCards`·`rerolled`·`slotStickers`·`hacked`·`needsSkillPick`·`picked`·`round`)은 화면 함수 머리에서 지역 변수로 꺼낸다 — 아래 람다가 같은 `draft` 객체만 잡으면 Compose가 바뀐 줄 모르고 카드 줄을 건너뛸 수 있다.
  - 연출 타이머는 `rememberCardPickAnim`의 컴포지션 스코프라 화면을 떠나면 끊긴다(마지막 픽 직후 나가도 아이템 화면이 뒤늦게 뜨지 않는다).
  - 시스템 뒤로가기: 서랍이 열려 있으면 서랍을 닫고(A-27), 아니면 드래프트 종료 확인(A-06b).
- 사용자가 볼 것: 위 **사용자 확인** 세 줄(13종 헤드라이너, 리롤 1회, 종료 → 홈 세로). 홈의 시작 카드·+ 메뉴에서 칼바람 시작.
