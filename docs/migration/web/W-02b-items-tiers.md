---
id: W-02b
title: 아이템 스탯·필터 + 티어리스트 계산
wave: W0
status: done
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
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-02b` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · W-02b 완료
**한 일**
- `core/items/stats.ts`: `computeStats(base, itemStats[])`(합산 순서를 RN과 같게 해 부동소수점 끝자리까지 일치), `STAT_DISPLAY_ORDER`(핵심 13 + 추가 10), `STAT_LABELS`(ko·en·unit·core·decimals), `formatItemStats(stats, locale)`(JSON 키 순서, 모르는 키·0 값 제외)
- `core/items/filters.ts`: `ITEM_FILTERS` 8종(all·fighter·marksman·assassin·mage·tank·support·boots, item-filters.ts 그대로), `ITEM_CATEGORIES` 오버라이드 32개, `ItemFilterKey`
- `core/items/text.ts`: `cleanItemDescription`(<stats> 블록 제거 + `cleanAugmentDescription`)
- `core/tierlist/tiers.ts`: `TIERS`·`COLUMNS`·`augTierOf`·`pct`·`formatSource(text, tierlist)`·`findTierRow(rows, key)`·`tierSections(rows, match?) → {tier, rows: TierRow[][]}[]`·`augmentGroups(row, gameData) → {rarity, list: {augment, tier}[]}[]`
- 테스트: iOS ItemMathTests·TierlistTests 골든 그대로 + RN check-tierlist.ts 섹션·검색·그룹·아이템 사전 검사. 전체 test 101·typecheck·build·e2e 52 통과

**공개 API**: 위 export 전부. 데이터는 모듈 import가 아니라 인자로 받는다(로케일별 로드라서) — `tierSections(gameData(locale).tierlist.aram, match)`, `augmentGroups(row, gameData(locale))`

**주의점**
- `jsToFixed`는 만들지 않았다 — JS `toFixed`가 원본이라 `pct`가 그대로 RN과 같다(`pct(0.1225) = "12.3%"` 테스트)
- RN과 이름이 다른 것: 섹션 필드 `title/data` → `tier/rows`(iOS `Section(tier, rows)`와 맞춤), 그룹 항목 `aug` → `augment`, 필터 목록 `FILTERS` → `ITEM_FILTERS`
- 티어리스트 아이템 이름 사전은 W-02a의 `gameData(locale).tierItemsById`를 쓴다(따로 헬퍼 없음). 아이콘은 `cdragonIconUrl(item.iconPath)`
- 필터 cdragon 아이콘은 `championClassIconUrl(filter.classTag)`, mci 아이콘은 `<Icon kind="mci" name={filter.icon}>`
- 라벨(`STAT_LABELS`·`ITEM_FILTERS`의 ko/en)은 RN처럼 데이터에 붙어 있다 — 화면에서 `meta[locale]`로 읽는다

**승격 후보**: 없음

**사용자가 볼 것**: 없음(화면 없음)
