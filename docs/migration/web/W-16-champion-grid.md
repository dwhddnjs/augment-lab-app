---
id: W-16
title: ChampionGrid
wave: W1
status: todo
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
- [ ] 초성 검색
- [ ] 역할 칩(전체 + 6, 재탭 해제)
- [ ] 4열(모바일)·8열(데스크톱), `localeCompare(locale)` 정렬
- [ ] 선택 토글 accent 테두리

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-16` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
