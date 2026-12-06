---
id: W-11
title: RarityCardFrame·AugmentTile
wave: W1
status: done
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
- [x] 9:14 비율, bg + 희귀도 frame, 아이콘 0.5W @0.227H, 글로우
- [x] 골드 수치 강조, compact 변형
- [x] AugmentTile(아이콘 + 희귀도 테두리)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-11` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 세 희귀도 카드가 앱과 같다(시안 Main 보드)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 한 일
- `ui/cards/RarityCardFrame.tsx`: 14:9 카드(H = round(W·14/9), 반경 0.07W), `bg` 위 `frame-<rarity>`를 CSS 배경 두 겹(100% 100%)으로, 아이콘 0.5W·중심 0.227H, 텍스트 0.459H−0.18·이름크기 ~ 0.9H·좌우 0.14W. 이름 2줄(`word-break: keep-all`), 설명 줄 수는 그려진 이름 줄 수(1·2)를 `useLayoutEffect`로 재서 `descLineCount`로 계산 → `-webkit-line-clamp`. 골드 수치 `--card-amount` 700. compact = 10/7.5/10.5, 그림자 없음.
- 그림자: 다크 = 등급 글로우 두 겹(blur 0.012W·0.056W, toFixed(1)), 라이트 = 등급 그림자색 2px·10px(알파 `--card-shadow-alpha`). 카드 자신은 `data-theme="dark"`(안쪽 dark 팔레트)라 모드는 조상 `[data-theme]`으로 본다(라이트 안의 다크 고정 영역 한 겹까지 처리).
- `ui/cards/AugmentTile.tsx`: 정사각, `--radius-md`, 희귀도(dark) 테두리 1, 배경 기본 `--hero-tile-bg`, 아이콘 0.75·글리프 그 0.8.
- 테스트 `cards.test.tsx`: 골드 수치 분할, 비율·폭·설명 줄 수, SSR 마크업(다크 고정·아트·blur·compact 그림자 없음·타일 크기).

### 공개 API
- `ui/cards/RarityCardFrame.tsx`: `<RarityCardFrame augment cardWidth compact? className? style?>` · `<CardArt rarity width>`(부모를 채우는 absolute — 부모에 position·크기·반경) · `cardShadow(rarity, width)→{className, style}`(펜타킬 스킬 카드는 gold) · `CARD_ASPECT`·`CARD_CORNER`·`CARD_ROW_PAD`·`CARD_GAP`·`CARD_HEIGHT_RATIO`·`cardWidthFor(screenW, screenH, gap?, heightRatio?, count?)`·`cardHeight(w)`·`RARITY_GLYPH`·`splitAmounts`·`descLineCount`
- `ui/cards/AugmentTile.tsx`: `<AugmentTile iconPath rarity size alt? background?='var(--hero-tile-bg)' className? style?>`

### 주의점
- 카드 이름은 `augment.name` 그대로(앱과 같음). 전환 증강 접두어가 필요하면 호출측이 `{...aug, name: augmentDisplayName(aug, locale)}`로 넘긴다.
- 카드 아트는 `/img/augment_card_*.png`(copy-assets가 Android drawable-nodpi에서 복사).
- 카드를 그리는 화면이 아직 없어 브라우저로는 보지 않았다(W1). W-25a·W-29b에서 처음 화면에 뜬다.

### 승격 후보
- 없음

### 사용자가 볼 것
- 칼바람 드래프트(W-25a 이후)에서 세 희귀도 카드·라이트/다크 그림자가 앱과 같은지, 커스텀 그리드 compact 카드, 빌드 카드의 타일.
