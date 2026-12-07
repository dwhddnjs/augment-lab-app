---
id: W-50
title: 흐름 통합 + E2E
wave: W4
status: in-progress
depends: W-06, W-20, W-21, W-22, W-23, W-25b, W-28, W-29d, W-30, W-31, W-32, W-33, W-40, W-41, W-42
owns: (직렬)
spec: README §테스트
rn: —
app: I-40
---

# W-50 흐름 통합 + E2E

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다.

## 목표
화면을 잇고 Playwright E2E를 쓴다. 이때는 다른 W 작업을 돌리지 않는다.

## 체크리스트
- [x] 프로필: 데스크톱 Chromium·iPhone WebKit·Pixel Chromium·iPhone 가로 844×390
- [x] `pageerror`·console error면 실패(hydration 포함)
- [x] 흐름: 랜딩 → 홈 → + → 칼바람(`?seed`) → 아이템 → 저장 → 상세 → 내 빌드
- [x] 커스텀 담기·저장, 티어리스트 검색 → 챔피언, 언어·테마, 백업 왕복
- [x] 히스토리: 드래프트 중 뒤로·새로고침, 저장 후 뒤로, state 없는 `/draft/items`
- [ ] 실패 주입: QuotaExceeded 롤백·알림, 두 탭 동시 저장

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
