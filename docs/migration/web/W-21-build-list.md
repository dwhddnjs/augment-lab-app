---
id: W-21
title: 내 빌드
wave: W2
status: done
depends: W-14, W-15
owns: web/src/features/build-list/
spec: home-builds.md §3
rn: src/features/builds/screens/build-list-screen.tsx
app: I-21
---

# W-21 내 빌드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
내 빌드 목록을 만든다.

## 체크리스트
- [x] 2열(모바일)·auto-fill(데스크톱, 시안 d-Builds)
- [x] 세그먼트 필터(전체·칼바람·커스텀)
- [x] 빈 상태 2종

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-21` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 모바일 큰 제목: 셸(W-06)이 모바일에서 화면 제목을 그리지 않아 피처가 `<h1>`(모바일만)을 단다 — W-32와 같음. 셸이 그리게 되면 지울 것.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `features/build-list/BuildListPage.tsx` — `useBuilds()` 최신순 목록, `Segmented` 필터, `BuildCard`(누르면 `nav.build(id)`, 길게·우클릭·삭제 버튼 → `ConfirmDeleteBuild`), 빈 상태 2종("빌드를 완료하면…" / "조건에 맞는 빌드가 없어요"). 로딩 중(null)엔 아무것도 안 그린다.
- **필터는 앱 값(전체·최근 7일·프리즘·커스텀)**: 이 파일 체크리스트의 "전체·칼바람·커스텀"은 spec·iOS와 달라 앱을 따랐다. 세그먼트는 빌드가 1개 이상일 때만.
- 그리드: 카드가 숫자 폭을 받아 `ResizeObserver`로 그리드 폭을 잰다(`cardWidthFor`). 모바일(<768) 2열 = (폭−12)/2, 데스크톱은 카드 최소 200으로 열 수를 채운다(1440 → 5열 217). 데스크톱 좌우는 상단 바와 같은 1200·32 단, 세그먼트 최대 480.
- 화면 확인(Playwright 헤드리스, 자기 포트 5230, 1440·iPhone 15): 빈 상태 문구 → 빌드 3개(오늘·2일 전 커스텀·20일 전) 저장 후 필터별로 7일 2개·프리즘 1개·커스텀 1개·전체 3개, 날짜 "오늘·12.5·11.17". 콘솔 오류 0.
- 테스트: `filterBuilds`·`cardWidthFor`.
- 주의점: 모바일 탭바는 /builds에서 "메인"이 켜진다(셸 동작 — 앱도 홈 스택 안).
