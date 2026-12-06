---
id: W-02a
title: 데이터 모델·로딩 + 텍스트
wave: W0
status: done
depends: W-00
owns: web/src/core/data/, web/src/core/text/
spec: data.md §1~§5, storage.md §2.1
rn: src/lib/{ddragon,hangul,augment-text,arrays}.ts, src/features/headliners/marked.ts, src/features/*/data/
app: I-02a, I-02b
---

# W-02a 데이터 모델·로딩 + 텍스트

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`data/*.json`을 타입 있는 모델로 읽고, 검색·텍스트 정리 함수를 옮긴다.

## 체크리스트
- [x] 모델 타입(증강·챔피언·스킬·헤드라이너·아이템·티어리스트·version) + `BuildHeadliner` 타입과 `parseBuildHeadliner`
- [x] 로케일 청크 로딩(W-00이 정한 시그니처) + 파생 인덱스
- [x] DDragon·CDragon URL과 폴백 체인(data.md §3)
- [x] `cleanAugmentDescription`·헤드라이너 마크업·치환자(data.md §4) + 골든 테스트
- [x] 초성 검색 `matchName`(data.md §5) + 골든 테스트
- [x] 저장소 `data/` JSON 정합성 테스트(네이티브 테스트와 같은 검사)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-02a` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음. (`GameData` 타입은 W-00 스텁의 `LocaleBundle & SharedBundle` 대신 명시 인터페이스로 바꿨다 — 내 owns 안이고 `loadGameData`·`gameData` 시그니처는 그대로)

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · W-02a 완료
**한 일**
- `core/data/models.ts`: 증강·챔피언·스킬·아이템(ItemStats)·헤드라이너 문구·티어리스트(TierRow·AugEntry·Tier)·TierItem·VersionInfo 타입, `BuildHeadliner`·`parseBuildHeadliner`(storage.md §2.1), `SKILL_KEYS`, `augmentDisplayName(aug, locale)`(전환 접두어), `CHAMPION_TAGS`·`championTagLabel`
- `core/data/load.ts`: `GameData`를 타입 있는 모델 + 인덱스로 채움 — `augmentsById`·`augmentPool`(modes에 aram)·`championsById`·`championsByKey`·`itemsById`·`itemPool`(aram-item-ids, items 순서)·`tierItemsById`. 필드 이름(augments·champions·championSpells·headliners·items·tierlistItems·version·tierlist·aramItemIds)은 스텁 그대로
- `core/data/arrays.ts`: `resolveIds(ids, map)`(모르는 id 버림), `sampleDistinct(pool, count, used, random?)`
- `core/data/cdn.ts`: DDragon·CDragon 주소, `augmentImageUrls`(large→base→small), `localAugmentIcon` → `/img/augments_<이름>.png`(copy-assets가 복사하는 Android 에셋), `championClassIconUrl`
- `core/text/`: `cleanAugmentDescription`, `fillFirst`(치환자 처음 한 번만), `parseMarked`·`stripMarks`, `matchName`(초성 검색)
- 테스트: iOS TextTests·CDNTests·GameDataTests의 골든 값 그대로 + 티어리스트 불변식(§8). 전체 test 50·typecheck·build·e2e 52 통과

**주의점**
- `cleanItemDescription`은 W-02b(`core/items/text.ts`) 몫이라 넣지 않았다 — `core/text/augment-text.ts`의 `cleanAugmentDescription`을 import해 쓰면 된다
- CDN 테스트는 버전을 `version.json`에서 읽는다(패치 갱신으로 깨지지 않게)
- `fillFirst`는 함수 치환이라 값에 `$&`가 있어도 그대로 들어간다(RN은 패턴으로 해석 — 실제 값엔 `$`가 없어 차이 없음)
- 챔피언 정렬(`localeCompare(b.name, locale)`)은 헬퍼를 만들지 않았다 — 쓰는 화면(W-16)에서 한 줄로

**사용자가 볼 것**: 없음(화면 없음)

