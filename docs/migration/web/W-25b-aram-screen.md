---
id: W-25b
title: 칼바람 화면 조립
wave: W2
status: todo
depends: W-24, W-25a, W-26, W-27, W-06
owns: web/src/features/aram/screen/, web/src/features/aram/AramPage.tsx, web/src/features/aram/search.ts
spec: aram.md §1·§3, design-system.md §3.5
rn: src/features/aram/screens/*
app: I-25b
---

# W-25b 칼바람 화면 조립

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
칼바람 화면을 조립한다.

## 체크리스트
- [ ] 헤더(나가기·로고·라운드·픽 현황)
- [ ] CardRow·선택/리롤 연출·busy 가드
- [ ] 가로 배치(데스크톱·폰 가로) / 세로 배치(시안 m-Aram)
- [ ] 키보드 1·2·3 선택, Esc 나가기
- [ ] `?seed` 결정론 + `search.ts` 테스트

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-25b` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 폰을 돌려도 진행 상태가 그대로다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
