---
id: W-13
title: 아이템 UI
wave: W1
status: todo
depends: W-02b, W-05, W-10
owns: web/src/ui/items/
spec: item-select.md §3, data.md §6
rn: src/features/items/components/*
app: I-13
---

# W-13 아이템 UI

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
아이템 아이콘·필터 바·스탯 패널을 만든다.

## 체크리스트
- [ ] 아이템 아이콘(선택 테두리·체크)
- [ ] ItemFilterBar 8탭(재탭 해제) — 세로(데스크톱)·가로 칩(모바일)
- [ ] ItemStatPanel(기본 + 증가분 accent)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-13` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
