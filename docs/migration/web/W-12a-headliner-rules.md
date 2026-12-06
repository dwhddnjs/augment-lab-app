---
id: W-12a
title: 헤드라이너 규칙
wave: W1
status: todo
depends: W-02a
owns: web/src/core/headliners/
spec: aram.md §2.1
rn: src/features/headliners/rules.ts
app: I-12a
---

# W-12a 헤드라이너 규칙

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
헤드라이너 13종 규칙을 옮긴다.

## 체크리스트
- [ ] 규칙 테이블·라운드 수·스티커 규칙
- [ ] 골든 테스트 — 13종 × 50판(네이티브와 같은 시드)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-12a` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
