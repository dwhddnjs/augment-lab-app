---
id: A-02a
title: 데이터 모델·로더·URL
wave: W0
status: done
depends: A-00
owns: native/android/app/src/main/java/com/augmentlab/core/data/, native/android/app/src/test/java/com/augmentlab/core/data/
spec: data.md §1·§2·§3·§8, android-mapping.md
rn: src/features/*/hooks/use-*.ts, src/features/*/types.ts, src/lib/ddragon.ts, src/lib/arrays.ts, src/lib/i18n.ts, src/lib/version.json, scripts/check-augment-data.mjs
ios: docs/migration/ios/I-02a-data-models.md
---

# A-02a 데이터 모델·로더·URL

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
번들 JSON을 읽는 모델과 조회 API를 만든다. 모든 화면이 이걸 쓴다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `@Serializable` 모델: Augment·Rarity, Champion·ChampionStats(20), ChampionSpells, Item(gold·stats), HeadlinerTexts, TierlistFile·TierRow(augments 튜플 배열), TierItem, Version
- [x] `AppLocale` (ko/en)
- [x] `GameData`
    - 현재 로케일 파일만 읽는다(앱: assets `data/`, 테스트: 저장소 경로). 로케일이 바뀌면 다시 읽는다.
    - 인덱스: byId, aramPool, aramItemIds Set, itemPool, tierItemsById
- [x] `augmentName(_:transmuted:)` 접두사, `resolveIds`
- [x] DDragon·CDragon URL 빌더 전부, 로컬 증강 아이콘 10개 매핑, `augmentImageUrls` 체인
- [x] `championTags` 순서와 ko/en 라벨
- [x] 테스트: 로더 결과를 원본 JSON에서 따로 다시 계산한 값과 비교 + URL 빌더 골든 값. (데이터 스냅샷 검사는 바꿈 — 진행 기록 참고) 기대값은 RN 함수를 `npx tsx -e`로 직접 실행해 뽑은 골든 값으로 비교한다(손으로 계산하지 않는다).

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-02a` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-02a-data-models.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- (A-00 정리) `app/src/main/java/com/augmentlab/app/MainActivity.kt`는 21f가 A-00 충돌 때 남긴 중복 스텁이다. 진짜 스텁은 `app/shell/MainActivity.kt`(매니페스트가 가리키는 쪽 확인). A-06a가 시작할 때 지운다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · A-02a 완료 (21f)
- **브랜치**: A-00(13a, 53e1044)이 dev에 머지되기 전이라 `native/A-00` 위에 쌓았다. **A-00 PR을 먼저 머지**해야 이 PR diff가 `core/data/` 두 폴더만 남는다(`git diff --name-only native/A-00`으로 확인).
- **만든 API** (`com.augmentlab.core.data`, android.* import 없음)
  - `AppLocale` { ko, en } — A-03은 이 타입을 쓴다(새로 만들지 않는다). `locale.name`이 파일 접미사·저장값과 같다.
  - `GameData(locale, read: (String) -> String)` — 파일 이름(`augments.ko.json`)을 받아 원문을 돌려주는 함수를 넘긴다. 앱: `{ assets.open("data/$it").bufferedReader().use { r -> r.readText() } }`
    - 목록·byId: `augments`·`augmentsById`, `champions`·`championsById`·`championsByKey`, `items`·`itemsById`
    - 칼바람 풀: `augmentPool`, `itemPool` / 그 밖: `championSpells`, `headlinerTexts`, `tierlist`, `tierItemsById`, `version`, `cdn`
    - `displayName(augment)` — 전환 접두사. `GameData.json`(ignoreUnknownKeys) — 다른 작업이 같은 설정으로 디코딩할 때 쓴다.
  - `GameDataStore(locale, load)`: `data: StateFlow<GameData>`, `setLocale()` — 실패하면 지금 데이터 유지. Compose에서는 `collectAsStateWithLifecycle()`.
  - `resolveIds(ids, table)` — 사라진 id는 버린다
  - `Cdn(ddragonVersion)`: `championSquareUrl`·`itemImageUrl`·`spellImageUrl` / companion: `championSplashUrl`·`championCenteredUrl`·`cdragonIconUrl`·`augmentImageUrls`(large→base→small, 로컬이면 빈 목록)·`localAugmentIcon`(→ drawable 이름 `augments_<이름>`)·`championClassIconUrl`. URL은 String.
  - `CHAMPION_TAGS`, `championTagLabel(tag, locale)`
  - 테스트 도우미 `RepoData.gameData(locale)` / `RepoData.text(name)` / `RepoData.raw(name)`(JsonElement) — 다른 영역 테스트가 그대로 쓴다.
- **iOS와 다른 점**
  - `Item.statOrder` 없음: kotlinx.serialization이 Map을 LinkedHashMap으로 읽어 원문 키 순서가 남는다. A-02c는 `item.stats.keys` 순서를 그대로 쓴다(테스트로 모든 아이템의 키 순서 = 원문 확인).
  - `regexReplace` 헬퍼 없음: Kotlin `String.replace(Regex, "$1")`가 JS `replace(/…/g,'$1')`와 같다. A-02b도 표준 Regex를 쓴다.
  - `Rarity`는 Kotlin 이름 `Silver/Gold/Prismatic`, JSON 값은 소문자(`@SerialName`).
- **확인**: `make -C native/android test` 19개 통과(GameData 12·Cdn 5·골격 2), `make -C native/android build` 통과(APK에 `assets/data/` 15개). URL 기대값은 RN `ddragon.ts`를 `npx tsx`로 실행해 뽑았다(버전 16.16.1 고정 — 패치가 바뀌어도 테스트는 그대로).
- 개수 스냅샷 같은 데이터 내용 검사는 iOS처럼 옮기지 않았다(`scripts/check-augment-data.mjs`가 지킨다).
