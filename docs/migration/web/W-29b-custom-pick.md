---
id: W-29b
title: 커스텀 픽 그리드
wave: W2
status: done
depends: W-29a, W-11, W-13
owns: web/src/features/custom/pick/
spec: custom.md §2, design-system.md §3.9
rn: src/features/custom/components/*
app: I-29b
---

# W-29b 커스텀 픽 그리드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
카드 그리드에서 담는다. 클릭과 드래그를 항상 둘 다 지원한다.

## 체크리스트
- [x] 티어 레일
- [x] 클릭 담기
- [x] pointer 드래그(180ms 누름, `touch-action:none`, 드래그 중 선택 막기)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-29b` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 한 일
- `pick/PickDrag.tsx`: `usePickDrag(draft, dropRef, onChange)` — 클릭 담기와 180ms 누름 pointer 드래그를 항상 둘 다. 판정은 DOM 없는 `PressGesture`(테스트)로 분리. 고스트 64(손가락−32, 0.9·1.05배, body 포털, 위치는 렌더 없이 transform 직접), 드롭 = `dropRef` 사각형 안에서 놓음, 넘나들 때만 `dropping` 변경. 드래그 중 body `user-select:none`, touchmove·contextmenu 막기, 그리드 `overflow:hidden`. 길게 누른 뒤의 click은 삼킨다(왼쪽에 놓아 취소한 카드가 담기지 않게). `DropVeil`(surface-overlay + `arrow-down-circle-outline` 28 accent).
- `pick/AugmentPickGrid.tsx`: 티어 레일(전체·실버·골드·프리즘, 활성 재클릭 = 전체, 세로 44 / 폰 세로는 가로 칩) + `RarityCardFrame compact` 그리드. 내용 폭 < 400이면 2열(시안 m-Custom), 아니면 3열(앱). 담긴 카드는 베일 + ✓16, `disabled`(다시 담기·끌기 없음). 화면 밖 카드는 `content-visibility:auto`.
- `pick/ItemPickGrid.tsx`: `ItemFilterBar` + `ItemIcon`(fluid) 그리드, 칸 `minmax(48px,1fr)` auto-fill(앱 8열 ≈ 50 근처, 64px 원본 이상 안 키움).
- 확인(Playwright 헤드리스, 자기 포트, CustomPage에 임시 하니스 — 커밋 안 함): 1440·390 세로·844×390 가로 콘솔 오류 없음. 클릭 담기, 마우스 180ms 누름 → 패널로 끌기(고스트·베일 뜸) → 담김, 왼쪽에 놓으면 취소·클릭으로도 안 담김. CDP 터치: 길게 눌러 위 패널로 끌면 담기고 그리드가 안 흐름(scrollTop 0), 바로 쓸면 스크롤(753)되고 안 담김.

### 공개 API (W-29d·W-29c)
- `usePickDrag(draft: CustomDraft, dropRef: RefObject<HTMLElement|null>, onChange: () => void): PickDrag` — `{ dragged, dropping, commit(payload), cellProps(payload), ghost }`. 화면에 하나 만들고 두 그리드에 같은 것을 넘긴다. `dropRef`는 가로 배치면 오른쪽 열 전체(= 앱 경계 x > 왼쪽 6.5/11), 세로면 위 선택 패널.
- `<AugmentPickGrid draft drag onChange>` · `<ItemPickGrid draft drag onChange>` — 높이는 부모가 준다(그리드만 스크롤). 티어·필터 변경도 draft에 대입 후 `onChange()`.
- `<DropVeil />` — 패널(W-29c)이 `drag.dropping`일 때 활성 열(`draft.target`)에 얹는다. 부모 `position:relative`.
- `DragPayload`·`LONG_PRESS_MS`(180)·`GHOST_SIZE`(64)·`PressGesture`·`pickCardWidth`.

### 주의점
- 셀에 `touch-action:none`을 주지 않았다: 셀 전체가 손잡이이자 그리드 스크롤 면이라 none이면 터치 스크롤할 곳이 카드 사이 8px뿐이다. 대신 `touch-action:manipulation` + 드래그가 시작된 뒤의 touchmove만 `preventDefault`(180ms 전 10px 넘게 움직이면 스크롤에 양보 = 앱 롱프레스 판정). CDP 터치로 둘 다 확인.
- 마우스는 스크롤과 다투지 않아 누른 채 움직여도 180ms 뒤에 시작한다(터치·펜만 10px에서 포기).
- 가득 참(6개)은 앱이 햅틱 경고뿐이라 웹은 `toast`("증강은 6개까지 담을 수 있어요")로 대신했다. 중복은 담긴 셀이 disabled라 일어나지 않는다.
- 세로에선 그리드 좌우 여백이 0 — 화면 좌우 여백(시안 16)은 W-29d가 준다.

### 사용자가 볼 것
- 실기기(iOS Safari·Android Chrome)에서 카드 길게 눌러 끌기와 그리드 스크롤이 서로 방해하지 않는지 — W-29d 조립 뒤에 볼 수 있다.

