---
id: W-27
title: 픽 현황 서랍
wave: W2
status: done
depends: W-11, W-12b, W-15
owns: web/src/features/aram/drawer/
spec: design-system.md §3.10
rn: src/features/aram/components/*drawer*
app: I-27
---

# W-27 픽 현황 서랍

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
고른 증강 서랍을 만든다.

## 체크리스트
- [x] 버튼으로만 열기(가장자리 스와이프 없음), Esc 닫기
- [x] 고른 증강 목록·헤드라이너 요약

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-27` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07
**한 일**
- `PickDrawer`를 채웠다 — W-15 `Drawer`(오른쪽, `<dialog>`, 딤·Esc로 닫힘, 가장자리 스와이프 없음) 안에 앱 `PickedDrawer` 그대로: 제목 "내 빌드" → 챔피언 요약(56 아이콘·accent 테두리 1.5·역할 칩·스탯 칩 5개) → `HeadlinerSummary compact` → "증강 n/6" 3열 그리드.
- 칸 크기 = (서랍 실제 폭 − 16×2 − 8×2) / 3. 서랍 폭은 CSS(min(340, 38vw|세로 85vw))가 정하므로 ResizeObserver로 잰다(닫힌 동안 폭 0이면 이전 값 유지).
- 채운 칸 = W-11 `AugmentTile`(바탕 `--hero-card-base`, 테두리 1.5로 덮음) + 이름 11/14 semibold 2줄(다크는 등급색, 라이트는 보조색 — 대비). 전환 증강은 `augmentDisplayName`으로 "전환: ". 빈 칸 = sunken + 점선 1.5. 6개 넘게 얻으면 칸이 늘어난다.
- 처음 포커스를 제목(`tabIndex=-1`·`data-autofocus`)에 — 안 주면 Chrome이 dialog(데스크톱)·스크롤 패널(가로)에 파란 포커스 링을 그렸다.

**공개 API**
- `features/aram/drawer/PickDrawer.tsx` `<PickDrawer open onClose picked? championId? headliner?>` — 스텁의 `open`·`onClose`는 그대로, 데이터 props는 선택으로 더했다. W-25b가 `picked={draft.picked}` `headliner={draft.progress}` `championId={search.champion}`로 넘긴다. `PickDrawerContent`(내용만, 테스트용), `PICK_SLOTS = 6`.

**화면 확인**(Playwright 헤드리스, 자기 dev 포트에 임시 마운트 — 스텁 AramPage라 라우트엔 아직 없다): 데스크톱 1440(서랍 340)·390 세로 다크/라이트(331.5)·844×390 가로(320.7, 내용이 길어 패널 스크롤). 콘솔 오류 0, Esc로 닫힘 확인.

**주의점**
- AugmentTile 아이콘 비율은 0.75(앱 서랍은 0.78) — 공용 타일을 그대로 썼다.
- 스와이프·"등장 연출 뒤부터 스와이프" 규칙은 웹 적응으로 없음. 여는 버튼은 W-25b 헤더.

**승격 후보**: 없음

**사용자가 볼 것**: W-25b 머지 뒤 칼바람 드래프트에서 헤더 버튼으로 서랍 열기·Esc/딤 닫기, 폰 가로에서 스크롤.
