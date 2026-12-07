---
id: W-29d
title: 커스텀 화면 조립
wave: W2
status: done
depends: W-04, W-06, W-29b, W-29c
owns: web/src/features/custom/screen/, web/src/features/custom/CustomPage.tsx, web/src/features/custom/search.ts
spec: custom.md §1·§2
rn: src/features/custom/screens/*
app: I-29d
---

# W-29d 커스텀 화면 조립

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
커스텀 화면을 조립한다. 빠른 모드 토글은 없다.

## 체크리스트
- [x] 헤더(검색·증강/아이템·저장·정렬)
- [x] 정렬 서랍(정렬만)
- [x] 저장 → 빌드 상세
- [x] 세로 배치(시안 m-Custom)
- [x] `search.ts` 테스트

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-29d` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `.srOnly`를 칼바람(`aram-screen.module.css`)과 똑같이 복사해 씀 → 공용 클래스(design/) 후보(coord 메모와 같음).

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `features/custom/screen/CustomScreen.tsx`(+ `CustomPage`는 위임만) — 헤더(X · 검색 `SearchField glass`(대상별 안내 문구) · 증강↔아이템 스위치(노브 180ms) · ✓ 저장 · ⚙ 정렬), 본문 좌 6.5(`AugmentPickGrid`/`ItemPickGrid`) : 우 4.5(`SelectedPanel`, 감싼 칸이 드롭 경계), 정렬 서랍(`Drawer` + `Segmented` 기본·이름순·티어순, 증강에만 적용 안내), 저장 실패·빈 저장 알림(`ConfirmDialog`).
- 빠른 모드 없음(웹은 클릭 담기 + 180ms 드래그 항상). 챔피언 파라미터가 없으면 `nav.launch('custom')`, 모르는 id는 그대로(챔피언 없음 → 저장만 막힘).
- 나가기: X·Esc → `nav.back()` → 셸 확인창("커스텀을 종료할까요?"). Esc는 `preventDefault`(안 하면 같은 Esc가 방금 뜬 확인창을 닫음), 입력창 안 Esc·열린 `<dialog>`는 건드리지 않는다. 저장 → `saveBuild` → `nav.build(id, {saved, replace})`(셸이 확인 없이 보냄).
- 세로(<768·portrait, 시안 m-Custom): 헤더 두 줄(X·스위치·✓⚙ / 검색), 위 그리드 · 아래 선택 패널(높이 42%). 폰 가로·데스크톱은 앱 가로 배치 그대로.
- 화면 확인(Playwright 헤드리스, 자기 포트 5260, 1440·iPhone 15 세로·가로): 빈 저장 → "저장할 내용이 없어요", 증강 2개 클릭 담기 → 2/6, 스위치 → 아이템(aria-checked), "군가" 검색 1개, 정렬 서랍 이름순, 저장 → `/build?id=…&saved=1`·빌드 custom=true·증강 2. Esc → 나가기 확인. 콘솔 오류 0.
- 테스트: `screen/search.test.ts`(빈 문자열·숫자·없음·다른 키 버림 — 기존 `../search.test.ts`는 owns 밖이라 따로 둠).
- 주의점: 진행 상태(draft)는 `CustomDraftView` 한 곳 — 세로↔가로로 바꿔도 담은 것이 남는다(배치는 CSS만 바뀜).
