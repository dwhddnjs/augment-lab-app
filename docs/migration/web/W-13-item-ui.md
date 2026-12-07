---
id: W-13
title: 아이템 UI
wave: W1
status: done
depends: W-02b, W-05, W-10
owns: web/src/ui/items/
spec: item-select.md §3, data.md §6
rn: src/features/items/components/*
app: I-13
---

# W-13 아이템 UI

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
아이템 아이콘·필터 바·스탯 패널을 만든다.

## 체크리스트
- [x] 아이템 아이콘(선택 테두리·체크)
- [x] ItemFilterBar 8탭(재탭 해제) — 세로(데스크톱)·가로 칩(모바일)
- [x] ItemStatPanel(기본 + 증가분 accent)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-13` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
없음.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07
**한 일**: `web/src/ui/items/`에 아이템 아이콘·필터 바·스탯 패널. 앱(iOS `UI/Items`, `ItemSelectParts.cell`)을 정답지로 옮겼다. 테스트 `items.test.tsx`(SSR 렌더·증가분 글자). typecheck·test·build·e2e 통과.

**공개 API**
- `ItemIcon.tsx` `<ItemIcon item size? selected? onClick? className?>` — 칸 = raised(선택 accent-subtle), 이미지 칸-4, 테두리 1 subtle / 선택 2 accent(내용 위에 덧그림), 오른쪽 위 ✓ 12. `onClick` 있으면 `<button aria-pressed>`, 없으면 `role="img"` 표시만. `size` 없으면 부모 폭을 채우는 정사각형(모바일 5열 그리드).
- `ItemFilterBar.tsx` `<ItemFilterBar active={ItemFilterKey|null} onChange={(key|null)=>…}>` · `ITEM_FILTER_BAR_WIDTH = 44`. 활성 탭·"전체" 재탭 → `null`. 기본은 세로 레일(아이콘 20 + 활성 점 4, 클릭 영역 ±10). 폰 세로(`max-width:767px` 이고 세로 또는 높이 501 이상 — 폰 가로는 레일)는 CSS만으로 가로 글자 칩(높이 34, 활성 accent-subtle, 시안 m-Items)이 된다. 가로 스크롤은 막대 자신이, 바깥 여백은 쓰는 쪽이.
- `ItemStatPanel.tsx` `<ItemStatPanel baseStats itemStats={ItemStats[]}>` — 유리(테두리 색만 border.subtle) + `<dl>` 캡션 행. 함께 `isStatVisible`·`addedText`·`formatNumber`.

**주의점**
- 역할 아이콘은 CDragon PNG를 CSS `mask`로 글자색에 칠한다(CDragon이 `Access-Control-Allow-Origin: *`라 됨 — 바뀌면 아이콘이 빈칸이 된다).
- 칩 글자는 `ITEM_FILTERS`의 라벨 그대로(ko "원거리딜러" — 시안은 "원거리"였으나 앱 라벨을 따름).
- 화면에 붙는 곳이 아직 없어 브라우저 확인은 W-28에서(W1 공용 UI라 dev 서버 확인 대상 아님).

**사용자가 볼 것**: W-28 화면에서 데스크톱 레일·390 폭 칩, 선택 테두리·✓, 스탯 증가분 accent.
