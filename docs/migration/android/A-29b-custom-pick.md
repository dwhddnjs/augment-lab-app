---
id: A-29b
title: 커스텀 픽 그리드·드래그
wave: W2
status: done
depends: A-11, A-13, A-29a
owns: native/android/app/src/main/java/com/augmentlab/feature/custom/pick/
spec: custom.md §2, design-system.md §3.9, android-mapping.md
rn: src/features/custom/components/{augment-pick-grid,item-pick-grid,drag-cell}.tsx
ios: docs/migration/ios/I-29b-custom-pick.md
---

# A-29b 커스텀 픽 그리드·드래그

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
왼쪽 그리드와 드래그 앤 드롭을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `TierRail` + 3열 카드 그리드(담김 표시), 아이템 그리드
- [x] 드래그: 180ms 길게 누르기 → 고스트 64, 리스트 스크롤 차단, 드롭 경계(6.5/11), 넘은 동안 강조 콜백, 취소 −1
- [x] 햅틱 3종, 빠른 모드(탭 추가)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-29b` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 드래그 손맛(시작 지연·고스트 위치)이 RN과 같다
- [ ] 스크롤과 드래그가 서로 방해하지 않는다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-29b-custom-pick.md`
- iOS 승격 후보:
  - 없음. `PressDim`(I-29c `Features/Custom/Selected/`)을 같은 화면 도메인이라 그대로 썼다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 햅틱 헬퍼 — 공용이 없어 `PickDrag`가 `View.performHapticFeedback`을 직접 부른다(시작 LONG_PRESS · 추가 CONTEXT_CLICK · 경고 REJECT(30+, 미만 LONG_PRESS)). 다른 화면도 쓰면 `ui/`로.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 만든 것(`feature/custom/pick/`):
  - `PickDrag` + `rememberPickDrag(draft: MutableState<CustomDraft>)` — 화면이 드래프트 상태를 넘긴다(CustomDraft가 불변이라 `commit`이 `draft.value`를 바꾼다). `boundary`는 **Compose root px**(본문 왼쪽 끝 + `PickDrag.leftWidth(bodyWidthPx)`), 패널은 `drag.dropping`, 맨 위에 `PickGhost(drag)`.
  - `AugmentPickGrid(draft, drag, bottomInset)`(티어 레일 + 3열), `ItemPickGrid(draft, drag, bottomInset)`(`ItemFilterBar` + 8열). 둘 다 `BoxWithConstraints`로 폭을 스스로 잰다. 체크 배지 `CheckBadge`는 internal.
  - `Modifier.dragCell(payload, enabled, drag)` — `awaitEachGesture`로 180ms 동안 터치 슬롭 안에 머물면 시작, 이후 이동을 소비해 그리드 스크롤을 막는다(`userScrollEnabled` 토글 불필요). 빠른 모드면 안 얹고 `pressable(0.7)` 탭이 담는다.
- 검증: `make -C native/android build` 통과.
- 주의점
  - I-29b는 `PressDim`(I-29c)을 썼지만 A-29c는 아직이라 공용 `pressable`(A-10)로 대신했다.
  - 고스트 위치는 `offset { }` 람다에서만 읽어 매 이동마다 리컴포즈하지 않는다.
  - 시스템 취소(ACTION_CANCEL)는 Compose가 손 뗌으로 줘서 경계 오른쪽이면 담긴다(RN은 −1 취소). 드물어 그대로 둔다(`ponytail:` 주석).
  - RN hitSlop 8(티어 레일)은 옮기지 않았다.
- 사용자가 볼 것: 아래 **사용자 확인** 두 줄(A-29d 조립 뒤에 볼 수 있다).
