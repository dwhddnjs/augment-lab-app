---
id: W-28
title: 아이템 선택
wave: W2
status: todo
depends: W-04, W-06, W-11, W-12b, W-13
owns: web/src/features/item-select/
spec: item-select.md
rn: src/features/items/screens/item-select-screen.tsx, src/features/items/hooks/use-item-select.ts
app: I-28
---

# W-28 아이템 선택

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
아이템을 고르고 빌드를 저장한다.

## 체크리스트
- [ ] 8탭(재탭 해제·전체 해제)·8열 그리드·트레이(눌러 빼기)
- [ ] 0개 저장 허용·저장 실패 알림
- [ ] history state 깨지면 `[]`/없음
- [ ] 세로 배치(시안 m-Items)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-28` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
