---
id: W-15
title: 소형 공용 UI
wave: W1
status: in-progress
depends: W-01, W-10
owns: web/src/ui/common/
spec: design-system.md §2.9
rn: src/components/ui/*
app: I-15
---

# W-15 소형 공용 UI

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
여러 화면이 쓰는 작은 컴포넌트를 모은다.

## 체크리스트
- [x] MoreLink·SettingsRow·TierMark·Segmented·SearchField·Pill
- [x] Drawer·Sheet(`<dialog>`, Esc 닫기, 포커스 가두기)·EmptyState
- [x] ConfirmDialog·Toast(알림) — `alert/confirm` 금지

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-15` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
