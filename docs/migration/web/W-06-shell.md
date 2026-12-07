---
id: W-06
title: 셸 — 탭바·상단 바·드래프트 레이아웃·nav
wave: W0
status: done
depends: W-01, W-03, W-10, W-15
owns: web/src/app/
spec: app-shell.md §3·§4, design-system.md §2.10
rn: src/components/navigation/*
app: I-06a, I-06b
---

# W-06 셸 — 탭바·상단 바·드래프트 레이아웃·nav

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
앱 셸과 화면 이동 API를 만든다.

## 체크리스트
- [x] 모바일(<768) 떠 있는 캡슐 탭바 62·여백 21 + 원형 `+`(시안 m-Home)
- [x] 데스크톱 상단 바(로고·메뉴·드래프트 시작, 시안 d-Home)
- [x] 폰 가로 `(orientation:landscape) and (max-height:500px)` → 상단 바 숨김
- [x] `useAppNav`·`AppLink` 구현(스텁 채움) — 로케일 유지, 챔피언은 slug, 드래프트 사이 이동은 replace
- [x] 드래프트 레이아웃 — 풀스크린, 스크롤 잠금, `useBlocker` → 나가기 확인(ConfirmDialog)
- [x] 404 화면
- [x] safe-area·`100dvh`·키보드가 탭바를 밀지 않음

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-06` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 폰 폭에서 탭바가 앱과 같은 위치·크기다
- [ ] 드래프트 중 뒤로가기 → 나가기 확인이 뜬다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- **`web/src/routes/{-$locale}/route.tsx`에 셸 연결(필수, 두 줄)** — 이게 없으면 탭바·상단 바·드래프트 나가기 확인이 화면에 안 나온다.
  ```ts
  import { AppShell } from '../../app/AppShell.tsx'
  // createFileRoute('/{-$locale}')({ beforeLoad…, component: AppShell })
  ```
  로컬에서 이 두 줄로 붙여 Playwright로 확인했다(아래 진행 기록). 커밋엔 넣지 않았다(라우트 파일은 W-00 뒤 고정).

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 셸·nav·404

**한 일**
- `app/AppShell.tsx` + `shell.module.css`: 로케일 레이아웃 component(승격 후보 참고). 주소로 모양을 고른다 — `/draft/*` 드래프트 레이아웃, `/404` 셸 없음, `/`·`/build` 상단 바만(모바일 탭바 없음), 나머지 상단 바 + 탭바. 탭바·상단 바는 둘 다 그리고 CSS 미디어쿼리가 고른다(프리렌더 hydration 일치).
  - 모바일(<768)·폰 가로(`(orientation:landscape) and (max-height:500px)`): Android `CustomTabBar` 값 그대로 — 캡슐 62·좌우 21·아래 21·`+` 원 62·간격 8, 선택 캡슐 안쪽 4·폭 35%·스프링(감쇠비 0.8·stiffness 400), 아이콘 가운데 24·라벨 10/600 가운데 45.5, 유리는 `GlassSurface kind="chrome"`, 탭바 밑 가장자리 효과(바탕색 0→0.22→0.8). house·chart.bar·`+`는 `Glyphs.kt` 좌표 그대로 SVG, person은 MI account-circle 27.2. 알림(`ConfirmDialog`)이 열리면 틴트가 회색. 폰 가로에서도 상단 바 대신 탭바(내비가 없어지지 않게).
  - 데스크톱: 시안 d-Home 상단 바(폭 1200·높이 64·모서리 16, 로고·메인/티어리스트/증강 도감/내 빌드·KO·EN·마이페이지·드래프트 시작). sticky + 흐림. 현재 메뉴는 Link의 `data-status=active`.
  - 탭바 화면은 본문 끝에 `--tab-bar-inset`(모바일 83, 데스크톱 0)만큼 여백을 셸이 넣는다. 터치 기기에서 입력에 포커스가 있으면 탭바를 숨긴다(키보드가 탭바를 밀지 않게).
  - 드래프트: `position:fixed`·`100dvh`·문서 스크롤 잠금. `useBlocker`(+beforeunload)로 드래프트 밖 이동을 막고 `ConfirmDialog`(destructive)로 묻는다. 문구는 앱 그대로(칼바람/아이템/커스텀). 드래프트 사이 이동과 `/build?saved=1`(저장 경로)은 확인 없이 통과.
- `app/nav.tsx`: `DraftItemsState.transmuted?: string[]` 추가(기존 필드 유지). `AppLink`에 `to="/tierlist/$champion" champion` · `to="/augments/$id" id` · `exact`. `tierlistChampion`은 id·slug 둘 다 받아 소문자로. `championSlug(id)`.
- `app/NotFound.tsx`: 404·제목·설명·"메인으로" 버튼(ko/en). 셸 밖(__root notFound)에서도 그려진다.
- `app/shell.test.ts`: 주소 → 셸 모양·선택 탭·드래프트 통과 규칙.

**공개 API**
- `AppShell`(라우트 component), 순수 함수 `appRoute(pathname)`·`shellKind(route)`·`tabOf(route)`·`draftMayLeaveTo(next)`.
- `nav.tsx`: `useLocale()`(그대로) · `useAppNav()` — `go`·`tierlistChampion(idOrSlug)`·`augment`·`build(id,{saved,replace})`·`launch(mode,headliner?)`·`closeLaunch`·`startAram`·`startCustom`·`items(state)`·`back()` · `<AppLink to=… exact?>` · `championSlug` · `DraftItemsState { champion, picked: string[], transmuted?: string[], headliner?: unknown }`.
- CSS 변수 `--tab-bar-inset`(셸 안, 떠 있는 버튼 위치용).

**드래프트 화면이 할 일(W-25b·W-28·W-29d)**
- X(닫기) = `nav.back()` — 셸이 나가기 확인을 띄운다. 화면이 따로 확인창을 띄우지 않는다.
- 저장 = `saveBuild(…)` → `nav.build(id, { saved: true, replace: true })` — 확인 없이 빌드 상세로.
- 칼바람 → 아이템: `nav.items({ champion, picked: picked.map(a => a.id), transmuted: picked.filter(a => a.transmuted).map(a => a.id), headliner: progress })`. W-28은 `transmuted`를 `NewBuild.transmutedIds`로, headliner는 `parseBuildHeadliner`로 다시 거른다.
- 드래프트 레이아웃이 풀스크린·스크롤 잠금을 준다. 안쪽 safe-area는 화면이 잡는다.

**화면 확인(Playwright 헤드리스, 자기 dev 포트, route.tsx 임시 연결)**
- 데스크톱 1440 `/home`: 상단 바 시안대로, "메인" 활성. `/en/tierlist`: 영어 메뉴.
- iPhone 15 세로 `/home`·`/tierlist`: 탭바 위치·크기·선택 캡슐 정상. iPhone 15 가로 `/mypage`: 상단 바 없음, 탭바 표시.
- `/nope/x/y`: 404 화면(셸 없음).
- 홈 → (SPA) `/draft/aram` → 브라우저 뒤로 → 확인창 "칼바람을 종료할까요?" → 계속(드래프트 유지) → 다시 뒤로 → 종료(홈). `/draft/items` → `/build?saved=1` replace: 확인 없이 이동. 콘솔 오류 없음(404 응답 로그 하나는 의도).

**주의점**
- 승격 전엔 셸이 화면에 없다 — 코디네이터가 route.tsx 두 줄을 넣어야 한다.
- 뒤로가기를 막는 동안 주소창은 이미 이전 주소를 보인다(TanStack blocker 동작). 계속을 누르면 되돌아온다.
- 랜딩 모바일 머리(로고·EN·시작)는 W-40 몫. 데스크톱 랜딩엔 셸 상단 바가 이미 있으니 W-40은 데스크톱 nav를 따로 그리지 않는다.
- 데스크톱 "드래프트 시작"·모바일 `+` 둘 다 `nav.launch('mode')` — 팝오버/원 버튼 배치는 W-23.

**사용자가 볼 것**: 폰 폭 탭바 위치·크기·아이콘 굵기가 앱과 같은지, 드래프트 중 뒤로가기 확인창.
