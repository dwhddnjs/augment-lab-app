---
id: W-11
title: RarityCardFrame·AugmentTile
wave: W1
status: todo
depends: W-01, W-02a, W-05
owns: web/src/ui/cards/
spec: design-system.md §2.7
rn: src/components/ui/rarity-card-frame.tsx, src/features/augments/*
app: I-11
---

# W-11 RarityCardFrame·AugmentTile

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
증강 카드 프레임과 작은 타일을 만든다.

## 체크리스트
- [ ] 9:14 비율, bg + 희귀도 frame, 아이콘 0.5W @0.227H, 글로우
- [ ] 골드 수치 강조, compact 변형
- [ ] AugmentTile(아이콘 + 희귀도 테두리)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-11` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 세 희귀도 카드가 앱과 같다(시안 Main 보드)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
