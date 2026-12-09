---
name: augment-check
description: "증강 데이터(data/augments.{ko,en}.json)를 수정·추가·삭제할 때마다 검수 페이지(docs/index.html)를 재생성하는 절차. 증강 아이콘 경로(CDragon Kiwi 폴더) 원칙 포함. 증강 데이터를 건드릴 때 반드시 읽고 따를 것."
version: 1.0.0
license: MIT
---

# 증강 데이터 변경 → 검수 페이지 갱신

`data/augments.{ko,en}.json`을 **수정·추가·삭제할 때마다** 검수 페이지를 반드시 재생성한다:

```bash
node scripts/gen-data-check.mjs   # → docs/index.html
```

- 검수 페이지는 **하나뿐이다**(`docs/index.html`). 칼바람 증강과 아이템을 상단 `데이터`
  칩으로 갈라 본다. 그래서 **아이템 데이터를 고칠 때도 이 페이지를 재생성**한다.
- ko/en을 `id`로 병합해 rarity별로 보여주고, 앱과 동일한 이미지 URL 규칙
  (`augmentImageUrls` large→base→small 3단 폴백 / `itemImageUrl`)으로 아이콘을 렌더한다.
- 아이템은 **앱 진열 풀만**(칼바람 111) 싣는다. 나머지는 저장된 빌드를 되살릴 때만
  쓰여 카드로 뜨지 않는다 — 검수 대상이 아니다.
- 같은 아이콘 파일을 공유하는 증강은 **"공유" 배지**로 표시(오류 아님).
- **신규**·**수치 미확인**·**비활성** 배지와 "앱·위키 수치가 다른 건" 목록은 `docs/augment-diff.json`에서 온다.
  이 파일은 `node scripts/apply-mayhem-patch.mjs --write`가 만든다.
- **설명 수정됨** 배지는 `docs/desc-edited.json`에서 온다. 라이엇 원문을 손으로 줄이거나 고쳐 쓴
  항목의 id 목록이고, 데이터셋별로 키가 나뉜다(지금은 `aram` 하나). 설명을 손볼 때마다 여기에
  id를 추가할 것.
- 데이터 변경 후 `docs/index.html`도 **함께 커밋**할 것.
- 새 패치를 반영하면 `data/version.json` 의 `patch`(마이페이지 "패치 버전")도 올릴 것.

## 네이티브 앱(`native/ios`·`native/android`)도 같은 JSON을 쓴다

두 앱은 데이터 파일을 **하나만**(저장소 `data/`) 둔다. iOS는 빌드 단계 "Copy Data JSON"
(`native/ios/Scripts/copy-data.sh`)이 `data/*.json`을 번들 `Data/`로, Android는 빌드 태스크
`copyDataJson`(`native/android/app/build.gradle.kts`)이 같은 파일을 `assets/data/`로 복사한다.
그래서 데이터를 고친 뒤에는 다음 넷(+ 아래 웹 둘)을 돌린다:

```bash
make -C native/ios build       # JSON만 바뀌어도 다시 복사된다(입력 목록 data-files.xcfilelist)
make -C native/ios test        # AugmentCore 테스트가 저장소 JSON을 그대로 읽어 정합성을 본다
make -C native/android build   # copyDataJson이 glob 입력이라 JSON만 바뀌어도 다시 복사된다
make -C native/android test    # core JVM 테스트가 저장소 JSON을 그대로 읽는다(iOS 테스트와 같은 검사)
```

웹(`web/`)도 같은 JSON을 빌드 때 직접 import 한다(복사 없음, 별칭 `@data`). 데이터를 고친 뒤:

```bash
npm --prefix web test          # core 테스트가 저장소 JSON을 그대로 읽는다(iOS·Android와 같은 골든)
npm --prefix web run build     # 프리렌더 — 챔피언·증강 페이지 수가 바뀌면 check-dist가 잡는다
```

- **JSON 파일을 새로 만들면** `native/ios/Scripts/data-files.xcfilelist`와 `data-outputs.xcfilelist`에
  한 줄씩 넣는다. 빠뜨리면 iOS 번들에 안 들어간다. Android는 glob(`data/*.json`)이라 따로 할 일 없다.
- **테스트가 데이터 검사 역할을 한다.** `GameDataTests.itemPoolKeepsItemOrder`(Android `GameDataTest`도 같은 이름)는
  `aram-item-ids.json`의 id가 전부 `items.*.json`에 있어야 통과한다 — DDragon이 아이템을 지우거나
  **id를 바꾸면** 여기서 걸린다.
- **걸리면 "삭제"로 단정하지 말고 이전·새 DDragon `item.json`을 이름으로 대조한다.** 라이엇은 같은
  아이템의 id를 바꾸기도 한다(16.16.1 → 16.24.1: 폭풍갈퀴 `3097` → `3095`, 이름·가격 동일 —
  16.16.1의 `3095`는 맵 비활성 "과거 아이템"이라 필터에서 빠져 있었다). id가 바뀐 것이면
  `aram-item-ids.json`의 id를 바꾸고, 세 플랫폼 GameData의 `ITEM_ID_ALIASES`(웹 `core/data/load.ts`·iOS `itemIdAliases`·
  Android `ITEM_ID_ALIASES`)에 옛 → 새 한 줄을 더한다(안 하면 옛 빌드에서 그 아이템이 사라진다).
- `CustomDraftTests` 등의 **개수·해시**(`count`·`hash`)는 RN 결과를 박아 둔 스냅샷이다.
  패치로 풀이 정말 바뀌었으면 `check-augment-data.mjs`의 `EXPECTED`처럼 지우지 말고 갱신하고,
  바뀐 내용을 검증 기록에 남긴다.
- 설명 길이 기준이 되는 네이티브 카드는 `native/ios/AugmentLab/UI/Cards/RarityCardFrame.swift`
  (`TextSpec` — 글자 크기 고정, 글 칸을 넘으면 잘린다)와 Android `ui/cards/RarityCardFrame.kt`다. RN `rarity-card-frame.tsx`는 R-01까지 함께 본다.

## 모드 구분이 먼저다 — 여기서 틀리면 전부 틀린다

`cherry-augments.json` 에는 **모드 구분이 없다.** 여기 있는 증강을 전부 칼바람으로 넣으면
다른 모드 전용 증강이 칼바람 풀을 오염시킨다(실제로 클래식 전용 55개가 들어갔던 적이 있다).

모드를 가르는 정답은 **`v1/augment-lists.json`** 이다:

| modeName | 이 앱의 모드 | 비고 |
| --- | --- | --- |
| `KIWI` | `aram` — 칼바람 나락 아수라장 | 26.24 풀 244개 → 앱 234개 (펜타킬 헤드라이너 5 · 수동 제외 5 빠짐 — 눈 폭발은 서버 비활성) |
| `KIWI_JADE` | 아수라장 클래식 스타일 | 앱에서 제거됨(2026-10-30) — 태그하지 않는다 |
| `CHERRY` | 아레나 | 앱에서 제거됨(2026-09-19) — 가져오지 않는다 |

칼바람 풀에 없으면 `modes: []`(**비공개** — 미출시·패치로 삭제·옛 클래식 전용) — 데이터는
남기되 뽑기·첫 설치 프리웜에는 안 쓴다. 옛 빌드가 참조할 수 있어 지우지 않는다.
패치 노트의 "삭제된 증강" 목록보다 **풀이 정답이다** — 26.21 에서 `으악, 내 동전!` 은 노트에
없었지만 풀에서 빠졌다.

**동명이인 함정**: CDragon 에는 이름이 같은 증강이 115쌍 있다(`ARAM_ADAPt` vs `ADAPt`).
한쪽만 모드 풀에 속한다. 이름으로 매칭하면 어느 쪽이 걸릴지 순회 순서에 달리므로,
**풀 소속을 이름보다 먼저 본다.** 확정한 `augmentNameId` 는 데이터에 저장해 이후 조회가
이 키 하나로 가게 한다.

## 패치 반영 절차

```bash
node scripts/apply-mayhem-patch.mjs --write    # (필요 시) 신규 증강 수집(KIWI 풀 소속만) + docs/augment-diff.json
node scripts/tag-augment-modes.mjs --write     # augmentNameId·modes 확정, 아이콘 CDragon 기준 교정
node scripts/tidy-augment-text.mjs --write     # 플레이버·군더더기 정리
node scripts/check-augment-data.mjs            # 정합성 검증 (개수 스냅샷·설명 길이·깨진 수치)
node scripts/tidy-augment-text.mjs --selftest  # 정제 정규식이 문장을 먹지 않는지
node scripts/gen-data-check.mjs               # 검수 페이지 재생성
```

두 스크립트 모두 **기존 증강의 아이콘을 바꾸지 않고 CDragon 과 다른 건만 리포트한다.**
CDragon 값이 인게임과 다른 경우가 있어서다(꽁! 은 게임에서 generic, 빵과 버터/치즈/잼은 앱의
개별 아이콘이 맞다). 리포트를 보고 사람이 판단한다.

### 신규 증강 설명은 손으로 쓴다 (26.21 부터)

26.21 부터 신규 증강의 stringtable 키가 해시(`{15ee3ba207}`)로만 나오고, Kiwi 계수도 map30 에
없다. 그래서 `apply-mayhem-patch.mjs` 의 신규 설명은 **위키 `MayhemAugmentData` 영문 초안**으로
채워진다(수치 포함). ko/en 최종 문장은 손으로 쓴다:

1. 공식 한국어 문장 — 직전 패치 대비 **새로 생긴 해시 키**만 추려(`latest` vs `16.(N-1)`
   `lol.stringtable.json`) 위키 영문 설명의 핵심어로 en 툴팁을 찾고, 같은 키의 ko 값을 쓴다.
2. 수치 — 위키 값. 레벨 비례는 `40~100`(ko) / `40-100`(en). 소환사 주문형 증강(트럼펫 폭발 등)은
   `Module:SpellData/data` 에 수치가 있다.
3. 길이 — 카드 6줄(아래)과 `check-augment-data.mjs` 의 130자를 둘 다 지킨다.
4. 신규 id 를 `docs/desc-edited.json` 에 추가.
5. 패치 노트와 위키 수치가 다르면 위키(게임 데이터 추출)를 따르고 검증 기록에 남긴다.

### 직전 패치들의 수치 변경도 확인한다

패치 노트의 아수라장 "증강" 변경 목록은 매 패치 나온다. 앱 설명에 수치·동작이 적힌 증강이면
반영해야 하는데, 신규 추가만 보다가 놓치기 쉽다(26.20 의 하체 운동의 날·주문 분산·도취가
26.21 작업 때야 발견됐다). 반영할 때 **마지막 반영 이후 모든 패치 노트**의 아수라장 섹션을 본다.

## 설명 길이

증강 카드는 폰트를 **고정**한다(카드마다 글자 크기가 달라지면 읽기 힘들다). 그래서 길이는
UI 가 아니라 데이터에서 맞춘다 — `rarity-card-frame.tsx` 가 `numberOfLines={6}` · `fontSize 8`
이라 **6줄을 넘기면 말줄임표로 잘린다**.

글자 수만 세면 안 된다. 명시적 줄바꿈(`\n`)이 든 설명은 129자로도 9줄이 된다(옛 아레나의
`불멸의 경계`가 그 경우였다). 그래서 `gen-data-check.mjs` 의 `estimateCardLines()` 가 어절 단위로
줄바꿈을 시뮬레이션해 **`잘림 ko N줄` / `잘림 en N줄` 배지**를 붙이고, `표시 > 설명 잘림` 칩으로
모아 본다. 폭 상수 `CARD_DESC_WIDTH = 109` 는 iPhone 15 가로 기준이다(시뮬레이터와 어긋나면
이 숫자만 조정).

`check-augment-data.mjs` 의 `LIMIT = 130` 은 줄바꿈을 못 보는 옛 근사다. 설명 정리가 끝나
잘림이 0건이 되면 `estimateCardLines` 를 공용으로 빼서 이 검사를 대체할 것.

수치 출처가 셋으로 나뉘니 섞지 말 것:

- **이름·rarity·아이콘** → CDragon `cherry-augments.json` (게임 클라이언트 실데이터, 최우선)
- **신규 증강 수치** → 게임 bin `map30.bin.json`의 `Augment_*` DataValues.
  stringtable 설명의 `@Var@`를 여기 값으로 채운다. CDragon 증강 JSON에는 수치가 없다.
- **기존 증강 수치** → 위키 `Module:MayhemAugmentData/data`. 다만 **일괄 반영 금지** —
  수치 차이 대부분이 패치 변경이 아니라 서술 상세도 차이라, 덮으면 다듬어 둔 설명이 무너진다.
  앱에 수치가 아예 없는 "명백한 누락"만 보강하고 나머지는 검수 페이지에서 눈으로 가린다.

위키는 Cloudflare 뒤에 있어 node `fetch`로는 403이 난다(스크립트가 `curl`로 우회).

## 아이콘 경로 원칙

- **CDragon 에 컬러 원본이 없으면(흰 `_small` 실루엣뿐) 위키 원본을 앱에 넣는다.**
  - `_small` 은 그레이스케일 흰 실루엣이라 컬러 아이콘들 사이에서 튄다.
  - `tintColor` 로 칠하면 안 된다. iOS 템플릿 렌더링이라 테두리·문양 구분이 사라진다(26.21 에서 시도·폐기).
  - 위키 `<이름>_mayhem_augment.png`(CDragon `_large` 와 픽셀 동일)를 받는다. `<이름>` = CDragon 파일명에서 `_small` 뺀 것(소문자).
  - **iOS**: `native/ios/AugmentLab/Assets.xcassets/augments-<이름>.imageset/<이름>.png`로 넣고(`Contents.json`은 기존
    imageset 복사), `AugmentCore/Sources/AugmentCore/Data/CDN.swift`의 `localAugmentNames`에 이름을 추가한다.
    `CDNTests`가 imageset 목록과 이 표가 같은지 본다. 검수 페이지도 이 표와 imageset을 읽어 그리므로,
    등록을 빠뜨리면 검수 페이지에서도 흰 실루엣으로 보인다.
  - **Android도 등록한다**: 같은 png를 `native/android/app/src/main/res/drawable-nodpi/augments_<이름>.png`로
    넣고(리소스 이름은 소문자·밑줄만), `core/data/Cdn.kt`의 `LOCAL_AUGMENT_NAMES`에 이름을 추가한다(`CdnTest`).
  - CDragon 이 `_large` 를 내면 표와 파일을 지운다(네이티브 imageset·`localAugmentNames`, Android drawable·`LOCAL_AUGMENT_NAMES` 포함).

- **ARAM Mayhem 증강은 `.../UX/Kiwi/Augments/Icons/...` 폴더 사용**. `Cherry`/`Strawberry`(Arena) 폴더를 쓰지 말 것.
- CDragon `cherry-augments.json`에서 rarity(`kSilver`/`kGold`/`kPrismatic`)가 데이터와 일치하는 `Kiwi` 항목을 정답으로 삼는다.

## 개수가 바뀌면 검사가 멈춘다 — 정상이다

어떤 증강이 어느 모드에 속하는지의 정답은 CDragon `augment-lists.json` 에만 있어서,
데이터 파일만 놓고는 모드 분리가 맞는지 논리적으로 검증할 수 없다. 자기 자신을 근거로
자기를 검사하는 꼴이 되기 때문이다(예전 검사가 `!modes.includes('aram') && modes.includes('aram')`
라는 모순식이라 영원히 통과했던 이유가 이것이다).

그래서 `check-augment-data.mjs` 는 사람이 확인한 시점의 개수를 `EXPECTED` 에 박아두고
흔들리면 멈춘다. 클래식 전용 55개가 칼바람에 섞이면 211 → 266 이 되므로 여기서 걸린다.

패치를 반영해 개수가 정말로 바뀌었다면 **검사를 지우지 말고 `EXPECTED` 를 갱신**하고,
무엇이 몇 개 늘고 줄었는지 검증 기록에 남길 것.

## map30 캐시

`apply-mayhem-patch.mjs` 는 20MB 짜리 `map30.bin.json` 을 `.cache/augment-data`(gitignore) 에
캐시한다. 하루가 지나면 자동으로 다시 받고, 새 패치가 떴는데 즉시 갱신하려면 `--refresh` 를 붙인다.
캐시가 깨졌으면 스크립트가 스스로 지우고 재실행을 안내한다.

## 데이터 PR은 main 기준 — 머지하면 앱 사용자에게 바로 간다

서버 트랙(`docs/migration/server/README.md`) 이후로 `data/`는 앱 출시 없이 발행된다(`docs/migration/spec/data-release.md`).

- `data/`·검수 페이지(`docs/index.html`·`docs/augment-diff.json`·`docs/desc-edited.json`) 변경은 **main을 기준으로 한 PR에서만** 한다. dev에서 고치지 않는다 — dev→main 승격 때 data에서 충돌이 나지 않게.
  코드가 같이 바뀌어야 하는 데이터 변경은 코드를 먼저 main에 올린 뒤 데이터 PR.
- 크론(`.github/workflows/data-sync.yml`)이 라이엇 패치 일정(패치일 +1·+2·+7일)에 맞춰 `data/auto` 브랜치로 PR을 만든다. 티어리스트만 바뀐 PR은 자동 머지, 나머지는 `data:review` 라벨 — 이 스킬의 절차(설명 손보기·스냅샷 테스트·검수 페이지)대로 고쳐 머지한다.
- main에 머지되면 웹 배포가 `/data/v1/`을 새로 발행하고, 앱은 **다음 실행 때** 새 데이터를 쓴다. 되돌리려면 `git revert` → 다시 발행.
- **옛 앱이 깨질 변경은 `/v1`에 올리지 않는다**: 필드 이름 바꾸기·빼기, 타입 바꾸기, 파일 이름 바꾸기. 항목 추가·삭제·값 변경·필드 추가만 된다(`data-release.md` §1.1).
- 원본 CDN에 컬러 아이콘이 없는 새 증강은 앱 에셋에 넣지 말고 `data/img/<id>.png`에 두면 증강 JSON의 `iconUrl`로 발행된다(S-10 이후).
