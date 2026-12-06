---
id: W-24
title: 칼바람 엔진
wave: W2
status: todo
depends: W-12a
owns: web/src/core/aram/
spec: aram.md §2
rn: src/features/aram/{rarity-odds,transmute}.ts, src/features/aram/hooks/*
app: I-24
---

# W-24 칼바람 엔진

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
칼바람 드래프트 상태 머신을 옮긴다.

## 체크리스트
- [ ] 희귀도 확률·뽑기(±3%p 골든)
- [ ] 선택·전환 `applyPick`, 리롤 1회
- [ ] 난수 주입(`seed`) — 같은 시드면 같은 결과
- [ ] 끝 처리

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-24` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
