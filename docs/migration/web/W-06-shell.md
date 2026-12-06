---
id: W-06
title: 셸 — 탭바·상단 바·드래프트 레이아웃·nav
wave: W0
status: todo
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
- [ ] 모바일(<768) 떠 있는 캡슐 탭바 62·여백 21 + 원형 `+`(시안 m-Home)
- [ ] 데스크톱 상단 바(로고·메뉴·드래프트 시작, 시안 d-Home)
- [ ] 폰 가로 `(orientation:landscape) and (max-height:500px)` → 상단 바 숨김
- [ ] `useAppNav`·`AppLink` 구현(스텁 채움) — 로케일 유지, 챔피언은 slug, 드래프트 사이 이동은 replace
- [ ] 드래프트 레이아웃 — 풀스크린, 스크롤 잠금, `useBlocker` → 나가기 확인(ConfirmDialog)
- [ ] 404 화면
- [ ] safe-area·`100dvh`·키보드가 탭바를 밀지 않음

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-06` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 폰 폭에서 탭바가 앱과 같은 위치·크기다
- [ ] 드래프트 중 뒤로가기 → 나가기 확인이 뜬다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
