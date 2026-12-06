---
id: W-02b
title: 아이템 스탯·필터 + 티어리스트 계산
wave: W0
status: todo
depends: W-02a
owns: web/src/core/items/, web/src/core/tierlist/
spec: data.md §6·§7·§8
rn: src/features/items/{stats,item-filters,text}.ts, src/features/tierlist/tiers.ts
app: I-02c, I-02d
---

# W-02b 아이템 스탯·필터 + 티어리스트 계산

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
아이템 합산 스탯·필터와 티어리스트 계산을 옮긴다.

## 체크리스트
- [x] `computeStats`·`formatItemStats` + 골든(data.md §8)
- [x] 역할 필터 8종(item-filters.ts 그대로)
- [x] 티어 그룹·`jsToFixed`·`pct(0.1225)="12.3%"` + 골든
- [x] `tierlist-items.{ko,en}.json` 이름 사전

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-02b` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
