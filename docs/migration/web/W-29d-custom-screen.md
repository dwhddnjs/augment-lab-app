---
id: W-29d
title: 커스텀 화면 조립
wave: W2
status: todo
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
- [ ] 헤더(검색·증강/아이템·저장·정렬)
- [ ] 정렬 서랍(정렬만)
- [ ] 저장 → 빌드 상세
- [ ] 세로 배치(시안 m-Custom)
- [ ] `search.ts` 테스트

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-29d` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
