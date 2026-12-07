---
id: W-29c
title: 커스텀 선택 패널
wave: W2
status: done
depends: W-29a, W-11, W-13, W-15, W-16
owns: web/src/features/custom/selected/
spec: custom.md §2
rn: src/features/custom/components/*
app: I-29c
---

# W-29c 커스텀 선택 패널

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
선택 패널·챔피언 변경·스탯 오버레이를 만든다.

## 체크리스트
- [x] 증강·아이템 두 칸(현재 네이티브 레이아웃)
- [x] 챔피언 변경(ChampionGrid)
- [x] 정보 → 스탯 오버레이

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-29c` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `ui/champions` ChampionGrid가 768 미만은 4열이라 폰 가로(시트 폭 ~734)에서 칸이 커서 한 줄만 보인다. 앱 커스텀 챔피언 변경은 8열 → 그리드 8열 조건에 `(orientation: landscape) and (max-height: 500px)`를 더할 후보.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `features/custom/selected/` — `SelectedPanel`(챔피언 행: 아이콘·이름·역할 + 정보·변경·재시작 알약 / 증강·아이템 5:5 두 칸: 라벨·`n/6`, 지금 칸만 accent 테두리, 드래그가 경계 안이면 그 칸에 `DropVeil`, 행은 왼쪽 3px 희귀도 띠 + 오른쪽 위 x 배지, 빈 칸은 점선 안내), `ChampionOverlays`(챔피언 변경 = 공용 `Sheet` + `ChampionGrid roles={false}`, 스탯 = 챔피언 머리말 + `ItemStatPanel`). 문구·치수는 Android `feature/custom/selected` 그대로.
- **공개 API(W-29d가 쓴다)**: `<SelectedPanel ref={dropRef} draft dropping={drag.dropping} onChange={rerender} className? />` — 패널이 draft를 직접 바꾸고(`toggleTarget`·`remove`·`removeItem`·`clear`·`championId = id`) `onChange`를 부른다. 오버레이 상태는 패널 안. `ref`는 루트 div(드롭 경계로 쓰기 좋다). `PICK_ROW_ICON = 30` export.
- 칸 전환: 지금이 아닌 칸의 머리·행·빈 자리·목록 아래 빈자리를 누르면 `toggleTarget`(지금 칸은 눌러도 아무 일 없음, 머리 버튼 disabled). 제거는 x 배지뿐. 재시작은 확인창 없이 비운다. 챔피언 변경에서 지금 챔피언을 다시 누르면 그냥 닫힌다.
- 화면 확인(Playwright 헤드리스, 자기 포트 5229, 1440·iPhone 15 가로, `CustomPage`에 임시 하네스를 얹어 보고 **커밋 전에 되돌림**): 증강 4·아이템 3 담김 → 아이템 칸 전환, 첫 증강 제거 3/6, 정보 → 스탯 시트(+950 등 합산), 변경 → 가렌 선택 시 행이 "가렌 전사 · 탱커"로 바뀌고 담은 것 유지, 재시작 0/6. 콘솔 오류 0.
- 테스트: `selected.test.tsx`(빈 칸 안내·개수·지금 칸 머리 disabled·담으면 행과 제거 배지).
- 주의점: 공용 `Sheet`는 안쪽 여백이 없어 호출측이 준다(`.changeSheet`·`.statSheet`). 데스크톱 스탯 시트는 높이를 내용에 맞췄다(공용 시트 고정 높이를 덮음).
