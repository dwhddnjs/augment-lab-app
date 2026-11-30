---
id: A-02c
title: 아이템 스탯·필터 계산
wave: W0
status: done
depends: A-02a
owns: native/android/app/src/main/java/com/augmentlab/core/items/, native/android/app/src/test/java/com/augmentlab/core/items/
spec: data.md §6, android-mapping.md
rn: src/features/items/stats.ts, src/features/items/item-filters.ts
ios: docs/migration/ios/I-02c-item-math.md
---

# A-02c 아이템 스탯·필터 계산

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
빌드 상세·아이템 선택·커스텀이 함께 쓰는 아이템 계산을 옮긴다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `computeStats(base, items)` — `{base, added, total}`, 규칙 표 그대로
- [x] `STAT_DISPLAY_ORDER`(핵심 13 + 추가), `STAT_LABELS`(라벨·단위·자릿수, ko/en)
- [x] `formatItemStats`
- [x] `ITEM_CATEGORIES` 오버라이드 32개 + 카테고리 판정 7종(79~208행 그대로) + `filter(category)`
- [x] 테스트: 고정 입력 3세트 계산, 태그 조합 17개 × 필터 8개(iOS와 같은 입력 — 실데이터 개수는 패치마다 바뀌어 고정하지 않음). 기대값은 RN 함수를 `npx tsx -e`로 직접 실행해 뽑은 골든 값으로 비교한다(손으로 계산하지 않는다).

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-02c` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-02c-item-math.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-02c 완료
- **만든 API** (`core/items/`)
  - `StatKey` — enum 선언 순서 = 표시 순서, 이름 = RN 키. `ko/en/unit/core/decimals`, `label(locale)`
  - `computeStats(base: ChampionStats, items: List<Map<String, Double>>): Map<StatKey, StatValue>`
  - `formatItemStats(item, locale)` / `formatItemStats(stats, locale)` — 순서는 `Item.stats`(LinkedHashMap)의 원문 키 순서
  - `ItemFilter.all` — 8개, 표시 순서. `matches(item)`, `label(locale)`, `icon`(`Icon.Mci` / `Icon.ClassTag`)
- **확인**: 골든 값은 RN 함수를 `npx tsx`로 다시 실행해 뽑았다(iOS I-02c 값과 같다). 부동소수점 끝자리까지 일치, JS `toFixed` 반올림(1.45 → 1.4)은 `BigDecimal(double)`로 맞춤. `make test`(ItemMathTest 6개)·`make build` 통과.
- **참고**: 현재 데이터(칼바람 아이템 111개) 필터별 개수 — 전사 19 · 원딜 20 · 암살자 9 · 마법사 25 · 탱커 17 · 서포터 14 · 신발 7. 패치마다 바뀌어 테스트에는 넣지 않았다.
