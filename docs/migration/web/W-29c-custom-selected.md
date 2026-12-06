---
id: W-29c
title: 커스텀 선택 패널
wave: W2
status: todo
depends: W-29a, W-11, W-13, W-15, W-16
owns: web/src/features/custom/selected/
spec: custom.md §2
rn: src/features/custom/components/*
app: I-29c
---

# W-29c 커스텀 선택 패널

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
선택 패널·챔피언 변경·스탯 오버레이를 만든다.

## 체크리스트
- [ ] 증강·아이템 두 칸(현재 네이티브 레이아웃)
- [ ] 챔피언 변경(ChampionGrid)
- [ ] 정보 → 스탯 오버레이

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-29c` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
