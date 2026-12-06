---
id: A-25a
title: 칼바람 카드·애니메이션
wave: W2
status: done
depends: A-11, A-12b
owns: native/android/app/src/main/java/com/augmentlab/feature/aram/cards/
spec: aram.md §3·§4, design-system.md §2.5·§3.5, android-mapping.md
rn: src/components/ui/{pick-card,reroll-button}.tsx, src/hooks/use-card-pick-anim.ts, src/features/aram/components/{aram-card,skill-card,card-marks}.tsx
ios: docs/migration/ios/I-25a-aram-cards.md
---

# A-25a 칼바람 카드·애니메이션

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
카드 한 장의 모양과 움직임을 완성한다. 엔진과는 값만 주고받는다(입력: 카드 데이터·상태, 출력: 탭·리롤 콜백).

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `PickCard`: 뒤집기 등장(index×90), 페이드 등장, 선택·비선택·리롤 퇴장 수치 그대로, rotateY 0일 때만 탭
- [x] 선택 확정 380ms, 리롤 교체 220ms 타이밍 헬퍼
- [x] `RerollButton` + 해킹 점멸(1300ms 주기)
- [x] `AramCard`, `SkillCard`, `CardMarks`(KDA·Worlds 배지, 스티커)
- [x] Preview: 카드 3장 행에서 등장·선택 재생

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-25a` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 뒤집기·선택 애니메이션이 RN과 같은 속도·궤적이다
- [ ] 해킹 점멸 주기
- [ ] 라이트 모드 리롤 아이콘

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-25a-aram-cards.md`
- iOS 승격 후보:
  - `CardEasing` / `Animation.cardEase(_:ms:)`(`PickCard.swift`) — Reanimated 곡선(inOutQuad·outQuad·outCubic)을 그대로 쓰는 `CustomAnimation`. I-26 `HeadlinerReveal`의 private `RNEasing`과 같은 것 → `UI/`나 `Design/`로 올려 하나로 합치기.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `RnEasing`(inOutQuad·outQuad·outCubic)·`RealTime`(시스템 배율 무시)·`reducedMotion()` — `feature/aram/cards/PickCard.kt` internal. A-26 헤드라이너 등장 연출도 같은 것이 필요하다 → `ui/design`(Motion)으로.
- 한글 단어 줄바꿈(WORD JOINER) — `ui/cards`(이름)·`feature/aram/cards/SkillCard.kt`(마크 텍스트) 두 벌 → 공용 헬퍼로.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `feature/aram/cards/` 4개
  - `PickCard.kt` — `CardExitMode`·`CardEntryMode`, `CardPickAnim` + `rememberCardPickAnim(count)`(`pick(i, commit)` 380ms · `reroll(i, swap)` 220ms · busy 가드 · `animating` · `roundKey`), `PickCard`, `CardRow(topOffset)`, `RnEasing`, `RealTime`, `reducedMotion()`
  - `RerollButton.kt` — `RerollButton(used, hacked, disabled, onClick)`: 36 원·사용 후 sunken/subtle·흐림 0.35·눌림 0.65, 해킹 그림 50(라이트 `-light`), 점멸 140/460/700ms(+scale 0.14), "애니메이션 삭제"면 점멸 없음
  - `AramCard.kt` — `AramCard(…, badge: BoxScope.() -> Unit, footer)`, 표식 `KdaBadge`·`WorldsBadge(cardWidth)`·`StickerMark(sticker, rarity)`·`StickerLabel(sticker?, cardWidth)`, Preview
  - `SkillCard.kt` — `SkillCard(skill, championId, index, cardWidth, exitMode, entryMode, disabled, onPick)`
- 검증: `make build`·`make test` 통과. 애니메이션은 Preview(인터랙티브)로 본다.
- A-25b가 알아야 할 것
  - 카드는 `key(anim.roundKey, augment.id) { AramCard(…) }`(스킬 카드는 `skill`) — 라운드마다 새로 만들어야 Flip이 돈다.
  - 타이머는 `rememberCardPickAnim`의 컴포지션 스코프라 화면을 떠나면 같이 끊긴다(iOS `cancel()` 불필요).
  - 표식: kda 보너스 → `badge = { KdaBadge() }`, worlds → `{ WorldsBadge(w) }`, 슬롯 스티커 → `{ StickerMark(id, rarity) }`. HEARTSTEEL 라운드면 모든 카드에 `footer = { StickerLabel(slotStickers[i], w) }`.
  - `SkillCard`·`StickerLabel`은 `LocalGameData`, `StickerLabel`은 `LocalAppSettings`(로케일)를 읽는다.
- 주의점
  - **원근**: Compose `cameraDistance`는 RenderNode에 그대로 가고 Skia가 ×72(px)로 쓴다(ui 1.13 바이트코드로 확인) → RN `perspective 900` = `12.5 × density`. 변환 순서(scale → rotateY → 원근)는 RN과 같다.
  - **시스템 배율**: Compose 애니메이션은 개발자 옵션 배율·"애니메이션 삭제"를 따른다. RN(`ReduceMotion.Never`)처럼 `withContext(RealTime)`으로 1배 고정. "애니메이션 삭제"(배율 0)를 RN Android처럼 동작 줄이기로 보고 Flip 대신 Fade, 점멸 생략.
  - 탭 가드: `rotateY.value == 0f`(Animatable은 현재값을 읽을 수 있어 RN과 같은 판정).
  - 리롤 버튼에 접근성 이름("리롤"/"Reroll")을 붙였다 — RN엔 없었다.
  - 스킬 카드 설명은 마크 경계를 넘어 붙은 한글 음절까지 WORD JOINER로 잇는다.
- 사용자가 볼 것: 위 **사용자 확인** 세 줄. Preview `카드 3장 — 등장·선택·리롤`(인터랙티브 모드: 카드 탭 = 선택, 리롤, 3번째 카드 해킹, K/DA·Worlds·스티커 표식, 아래 스킬 카드).
