---
id: W-29b
title: 커스텀 픽 그리드
wave: W2
status: todo
depends: W-29a, W-11, W-13
owns: web/src/features/custom/pick/
spec: custom.md §2, design-system.md §3.9
rn: src/features/custom/components/*
app: I-29b
---

# W-29b 커스텀 픽 그리드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
카드 그리드에서 담는다. 클릭과 드래그를 항상 둘 다 지원한다.

## 체크리스트
- [ ] 티어 레일
- [ ] 클릭 담기
- [ ] pointer 드래그(180ms 누름, `touch-action:none`, 드래그 중 선택 막기)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-29b` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
