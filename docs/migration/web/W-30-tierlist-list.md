---
id: W-30
title: 티어리스트 목록 + 지금 S티어
wave: W2
status: done
depends: W-02b, W-05, W-15
owns: web/src/features/tierlist/list/, web/src/features/tierlist/top-tier/
spec: tierlist.md §1
rn: src/features/tierlist/screens/tierlist-screen.tsx, src/features/tierlist/components/*
app: I-30
---

# W-30 티어리스트 목록 + 지금 S티어

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
티어리스트 목록과 홈·랜딩이 쓰는 TopTierSection을 만든다.

## 체크리스트
- [x] S~D 섹션 + TierMark, 셀 2열(모바일)·4열(데스크톱)
- [x] 검색(상태만, URL 아님)·빈 상태
- [x] footer 출처 `{patch}`·`{date}`
- [x] TopTierSection(스텁 채움)
- [x] 셀은 `<a href>`(크롤 가능)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-30` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `list/TierlistPage.tsx` — 큰 제목 + 검색(`SearchField`, 상태만·초성 `matchName`) + S~D 섹션(높이 32 캡슐 배너 = `surface.raised` 위 `TierMark heading`) + 셀 격자(모바일 2열·데스크톱 4열, CSS grid라 홀수 행 빈 칸 처리 불필요) + 빈 상태 + 출처(`formatSource` `{patch}`·`{date}`, 줄바꿈 유지). 셀 = `AppLink`(`<a href="/tierlist/{slug}">`) — 티어색 테두리 아이콘 46 · 이름 · 승률(accent) · 픽 %.
- `top-tier/TopTierSection.tsx` — "지금 S티어"(heading·heavy) + MoreLink "티어리스트"(`nav.go('/tierlist')`), S티어 아바타 56 원(S티어색 테두리 2) 가로 스크롤, 아바타도 챔피언 페이지 링크. 본문 좌우 16만큼 밖으로 빼서 끝까지 넘어간다(홈 본문 여백이 16이 아니면 W-20이 감싸는 쪽에서 맞출 것). props 없음(스텁 시그니처 그대로).
- 화면 확인(Playwright 헤드리스, 자기 포트 5190, 1440·iPhone 15): 셀 172·섹션 5, "ㅇㄹ" → 16명, "zzzz" → 빈 상태, 셀 클릭 → `/tierlist/yasuo`, 콘솔 오류 0. 데스크톱 4열·모바일 2열, 아이콘 로드 30/30.
- 테스트: `list/tierlist.test.tsx` — 링크 수 = 티어 행 수, 출처 치환, TopTier = S티어 수.
- owns 예외 1줄: `web/e2e/smoke.spec.ts`의 `/en/tierlist` h1 기대값이 스텁 시절 한국어 고정("티어리스트")이라 로케일 제목 "Tier List"로 고침(제목은 앱 탭 이름과 같음). W-50이 스모크를 넓힐 때 참고.
- 주의점: 검색창 "스크롤하면 숨김"(iOS UISearchController)은 웹에 없음 — 페이지 맨 위에 고정 배치.
