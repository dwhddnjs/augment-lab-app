---
id: W-28
title: 아이템 선택
wave: W2
status: done
depends: W-04, W-06, W-11, W-12b, W-13
owns: web/src/features/item-select/
spec: item-select.md
rn: src/features/items/screens/item-select-screen.tsx, src/features/items/hooks/use-item-select.ts
app: I-28
---

# W-28 아이템 선택

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
아이템을 고르고 빌드를 저장한다.

## 체크리스트
- [x] 8탭(재탭 해제·전체 해제)·8열 그리드·트레이(눌러 빼기)
- [x] 0개 저장 허용·저장 실패 알림
- [x] history state 깨지면 `[]`/없음
- [x] 세로 배치(시안 m-Items)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-28` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음. (참고: `MAX_ITEMS`는 `core/custom/draft.ts`에서 가져온다 — 앱 `Item.maxPerBuild`처럼 `core/items`에 두는 편이 자연스럽다)

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 한 일
- `features/item-select/`: `ItemSelectPage.tsx`(화면), `state.ts`(history state 방어 파싱 `parseItemsState`·`toggleItem`·`buildPayload`) + `state.test.ts`, `item-select.module.css`.
- 데스크톱·폰 가로 = 앱 가로: 머리(X·"아이템 선택 n / 6"·✓ tint) / 왼쪽 7 = 세로 `ItemFilterBar` + 8열 `ItemIcon` 그리드(위·좌·우 테두리) + 떠 있는 6칸 트레이(눌러 빼기, 빈 칸 점선 +) / 오른쪽 3 = 챔피언 행·`ItemStatPanel`·`HeadlinerSummary compact`·증강 3열(`AugmentTile` + 이름, 전환은 `augmentDisplayName`, 라이트는 보조색).
- 폰 세로(시안 m-Items, `ItemFilterBar`와 같은 미디어쿼리) = 가로 칩 + 5열 그리드 + 아래 "〈챔피언〉 스탯 보기 · 체력 · 공격력" 버튼(→ `Sheet`에 오른쪽 패널) + 트레이(칸 48).
- 저장: `saveBuild({mode:'aram', championId, augmentIds, transmutedIds, itemIds, headliner})` → `nav.build(id, {saved:true, replace:true})`. 0개 허용, 실패하면 `toast('빌드 저장에 실패했어요')`, 두 번 눌림 방지. 닫기는 `nav.back()`(셸이 "저장하지 않고 나갈까요?").
- 화면 확인(Playwright 헤드리스, 자기 포트): 데스크톱 1440×900·390×844(+ 스탯 시트)·844×390 라이트. 4개 담기 → "4 / 6"·✓ 배지·트레이 채움, 저장 실패(localStorage.setItem 던짐) → 토스트, 성공 → `/build?id=…&saved=1`, 저장값에 `transmutedIds:["spin-to-win"]`·헤드라이너 들어감. 콘솔 오류 없음.

### 주의점
- 챔피언을 모르면(직접 진입·깨진 state) 저장 버튼을 끈다 — 챔피언 없는 빌드가 저장되지 않게. 그리드·필터는 그대로 쓸 수 있다.
- 웹 적응으로 뺀 것: 가로 준비 가드(회전 없음), 아이콘 prefetch(프리웜 제외 규칙).
- 넓은 화면에서 칸·증강 카드는 96에서 멈춘다(64px 원본이 흐려짐, 시안 d-Items 96). 그리드는 영역 가운데.

### 사용자가 볼 것
- 칼바람 드래프트 끝 → 아이템 화면: 데스크톱·폰 세로·폰 가로 배치, 라이트 모드 증강 이름 색.

