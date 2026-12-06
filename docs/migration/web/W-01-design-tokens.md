---
id: W-01
title: 디자인 토큰 — tokens.css·타이포·Icon
wave: W0
status: todo
depends: W-00
owns: web/src/design/
spec: design-system.md §1·§4·§5·§7, android-mapping.md
rn: src/constants/theme.ts
app: I-01, A-01
---

# W-01 디자인 토큰 — tokens.css·타이포·Icon

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
앱 토큰을 CSS 변수로 1:1 옮긴다. 이후 모든 화면은 이 변수만 쓴다.

## 체크리스트
- [x] `tokens.css` — 다크·라이트(`[data-theme]`), 희귀도·티어·헤드라이너 색, 간격·반경, 유리 변수(contentGlassFill·rim, 테두리 0.75)
- [x] 타이포 6종 클래스 — 고정 줄높이, 시스템 폰트 스택 + Windows·Linux Pretendard 폴백
- [x] `<Icon kind="mci|mi" name>` — Android와 같은 아이콘 폰트·glyphmap, SF→MCI 표(android-mapping.md)
- [x] 리터럴 검사 테스트 — `web/src/**`(design 제외)의 `#hex`·`rgb(` 리터럴을 실패로

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-01` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 다크·라이트를 바꿔 보면 색이 앱과 같다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
