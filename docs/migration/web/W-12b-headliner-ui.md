---
id: W-12b
title: 헤드라이너 UI
wave: W1
status: done
depends: W-12a, W-05, W-01
owns: web/src/ui/headliner/
spec: design-system.md §2.9, data.md §4.2
rn: src/features/headliners/components/*
app: I-12b
---

# W-12b 헤드라이너 UI

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
헤드라이너 로고·요약·마크 텍스트를 만든다.

## 체크리스트
- [x] 로고 메타(크기 박스)
- [x] DetailCardRow(왼쪽 강조선)
- [x] Summary·MarkedText·SkillIcon

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-12b` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
### 2026-12-07 · 완료
- 한 일: `ui/headliner/`에 assets.ts(로고 메타·px 표·logoBoxHeight·logoInkLeft·Worlds 카드 마크·스킬 카드 장식·스티커 초상), HeadlinerLogo(판·plain), SkillIcon(키 배지), MarkedText(+skillMarkColor·statMarkColor), DetailCardRow, HeadlinerSummary(+compact). 테스트 7개(에셋 존재·px 표 = PNG 헤더, 잉크 식, 렌더).
- 공개 API
  - `<HeadlinerLogo id size plain? className? style?>` — 판(0.12 여백, --hero-card-base) / plain(size = 상자 높이, 폭 = size×aspect). 장식(aria-hidden)
  - assets.ts `HEADLINER_LOGOS[id]`{src·light?·small?·px·aspect?·ink?·inkLeft?} · `WHITE_LOGOS` · `logoBoxHeight(id, inkSize)` · `logoInkLeft(id, boxHeight)`(세로선 맞출 땐 margin-left: -값) · `WORLDS_CARD_MARK`{src·ink·aspect} · `SKILL_CARD_ART`{swirl·iconFrame} · `stickerPortrait(id)`
  - `<SkillIcon spell? skill size>`
  - `<DetailCardRow accentColor title description? compact? icon meta? className? style?>` — accentColor는 CSS 값(`'var(--rarity-gold)'`), title·description은 ReactNode
  - `<MarkedText text colors>` — 조각(Fragment 배열)만 내놓는다. `skillMarkColor`(e·s·h·b → --skill-*), `statMarkColor`(k·ad·ap·as·hp·sv → --stat-*)
  - `<HeadlinerSummary headliner? championId? compact?>` — 없거나 모르는 id면 null. 로케일은 useLocale, 데이터는 gameData(locale)
- 주의점
  - 라이트 모드 분기는 CSS(data-theme)로 한다 → 프리렌더 HTML에서도 맞다. plain 흰 로고 6종은 `mask` + `background: var(--text-primary)`로 칠하고, 커맨드 라인은 `--logo-light` 그림으로 바꾼다. 라이트 페이지 안 `data-theme="dark"` 영역이면 원본으로 되돌린다(ui/cards 그림자와 같은 선택자).
  - 로고는 `<img>`가 아니라 CSS 배경이다(마스크 틴트 때문). 앱은 그림 비율을 파일에서 읽지만 웹은 렌더 전에 알아야 해서 `px`를 적어 뒀다 — 테스트가 PNG 헤더와 비교하니 그림을 바꾸면 테스트가 알려 준다.
  - DetailCardRow 왼쪽 3 강조선은 `box-shadow: inset 3px 0 0` — 바깥 모양에서 3 들인 같은 모양을 뺀 초승달이라 iOS `Path.subtracting`과 같은 모양(모서리를 따라 가늘어짐). hairline도 inset 그림자로 그리고 강조선이 위에 덮는다. continuous 모서리는 없다(일반 radius).
  - 스티커 문구 색: 카드가 `data-theme="dark"`라 `var(--stat-*)`가 다크 값으로 잡힌다(앱의 `.dark` 고정과 같다).
  - 커맨드 라인 리롤 그림은 W-10 `RerollButton`이 이미 쓰고 있어 assets에 두지 않았다.
- 승격 후보: 없음
- 사용자가 볼 것: 아직 이 조각을 쓰는 화면이 없다. 빌드 상세(W-22)·서랍(W-27)·아이템 선택(W-28)이 붙으면 — 라이트 모드 plain 흰 로고 6종이 글자색으로 칠해지는지, DetailCardRow 왼쪽 강조선 모서리, 하트스틸 아펠리오스 모루 아이콘.
