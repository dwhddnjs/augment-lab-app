---
id: W-16
title: ChampionGrid
wave: W1
status: done
depends: W-02a, W-05, W-15
owns: web/src/ui/champions/
spec: launch.md §2
rn: src/features/champions/components/*
app: I-23, I-29c
---

# W-16 ChampionGrid

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
챔피언 선택 그리드를 공용으로 만든다(런치·커스텀 변경이 함께 쓴다).

## 체크리스트
- [x] 초성 검색
- [x] 역할 칩(전체 + 6, 재탭 해제)
- [x] 4열(모바일)·8열(데스크톱), `localeCompare(locale)` 정렬
- [x] 선택 토글 accent 테두리

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-16` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · W-16 완료
- 한 일: `ui/champions/ChampionGrid.tsx` + `champions.module.css` + 테스트. 앱 `ChampionSelectScreen.ChampionGrid`(런치)·`ChampionChangeOverlay`(커스텀)를 하나로.
  - 검색창(`SearchField` nav, "챔피언 검색 (초성 가능)", `matchName`)은 위에 고정, 역할 칩·그리드는 함께 스크롤. 터치 스크롤을 시작하면 입력 blur(앱 키보드 내림).
  - 역할 칩: 전체(`square.grid.2x2.fill`) + `CHAMPION_TAGS` 6개(CDragon 아이콘을 mask로 글자색), 활성 = accent + accent-subtle, 활성 칩 재탭 = 해제.
  - 그리드 4열, `min-width:768px`에서 8열(폰 가로 844도 8열). 칸 = 정사각 이미지(radius md, 테두리 1.5 default / 선택 2.5 accent) + 이름 t-label 한 줄. 눌림 0.7. 결과 없으면 `EmptyState` "결과 없음".
- 공개 API: `<ChampionGrid selectedId onSelect roles?=true className?>` — `onSelect(id | null)`(고른 칸을 다시 누르면 null), 높이는 부모가 정한다(루트 `height:100%`, 내부 스크롤). `filterChampions(champions, tag|null, query, locale)` = 역할·초성 필터 + `localeCompare(locale)` 정렬.
- 주의점: 로케일은 `useLocale()`(라우터 컨텍스트 필요). 커스텀 챔피언 변경(W-29c)은 `roles={false}`, null은 무시(`id && …`). 검색어·역할은 내부 상태라 그리드를 다시 마운트하면 초기화. 프리페치는 웹 적응(프리웜 뺌)대로 안 함 — 이미지는 GameImage lazy.
- 화면 확인(Playwright 헤드리스, 임시 하니스로 자기 dev 포트에 마운트, 커밋 안 함): 1440 = 8열, 390 = 4열, 844×390 = 8열. 칩 탱커 + "ㄱㄹ" → 가렌·갈리오. 선택 토글 accent 테두리·이름 accent, 재탭 해제. 콘솔 오류 없음.
- 사용자가 볼 것: 아직 쓰는 화면 없음 — W-23 런치·W-29c 커스텀에서 본다.
