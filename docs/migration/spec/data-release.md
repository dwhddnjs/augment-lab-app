# 게임 데이터 발행·적용 명세

패치 데이터를 앱 출시 없이 바꾼다. `data/`(git)가 원본이고, 웹 배포(Cloudflare Pages)가 같은 데이터를 `/data/v1/`에 함께 올린다. 앱은 그걸 받아 **다음 실행 때** 바꿔 끼운다.

## 1. 발행 형식 (W-73 — `web/scripts/emit-data-release.ts`, 웹 build의 한 단계)

```
https://augmentlab.pages.dev/data/v1/manifest.json        ← 캐시 안 함(매번 재검증)
https://augmentlab.pages.dev/data/v1/<sha256>.json        ← 15개, 영원히 캐시(내용이 바뀌면 이름이 바뀐다)
https://augmentlab.pages.dev/data/v1/img/<파일>.png       ← 원본 CDN에 없는 증강 아이콘(data/img/), 1주 캐시
```
manifest:
```json
{
  "format": 1,
  "releaseId": "691b5536a1c2",
  "publishedAt": "2026-12-10T04:30:00.000Z",
  "patch": "26.24",
  "ddragonVersion": "16.24.1",
  "files": {
    "augments.ko.json": { "sha256": "9f2c…", "size": 182311, "path": "/data/v1/9f2c….json" },
    "…": "data/*.json 15개 전부. 키 = data/ 안의 파일 이름"
  }
}
```
- `releaseId` = 발행한 커밋의 짧은 해시(12자). 앱은 이 값이 바뀌었을 때만 받는다.
- `patch`·`ddragonVersion`은 `data/version.json`에서 그대로.
- 헤더(`web/public/_headers`): manifest `Cache-Control: no-cache`, 해시 파일 `public, max-age=31536000, immutable`, `/data/v1/img/*` `public, max-age=604800`, 모두 `Access-Control-Allow-Origin: *`.
- 빌드가 실패하는 조건: 15개 중 하나라도 없음, JSON이 아님, `version.json` 없음.

### 1.1 `/v1`과 `/v2`
옛 앱은 `/data/v1/`만 안다. **옛 앱의 디코더가 깨질 변경은 `/v2`로 올린다**(`/v1`은 마지막 호환 데이터로 그대로 두거나, 더는 갱신하지 않는다 → 옛 앱은 번들로 돈다).
| `/v1`에서 해도 되는 것 | `/v2`로 가야 하는 것 |
|---|---|
| 항목 추가·삭제, 값 변경, **필드 추가**(iOS Codable·Android `ignoreUnknownKeys`·웹 모두 모르는 필드를 무시한다) | 필드 이름 바꾸기·빼기, 타입 바꾸기, 새 파일을 앱이 **반드시** 읽어야 하는 변경, 파일 이름 변경 |

## 2. 앱이 받는 방법 (X-73)

### 2.1 저장 위치
| 플랫폼 | 폴더 | 백업 제외 |
|---|---|---|
| iOS | `Application Support/DataRelease/<releaseId>/` | `isExcludedFromBackup = true` |
| Android | `filesDir/data-release/<releaseId>/` | `allowBackup=false` 이미 |

작은 값 저장소 키:
| 키 | 값 |
|---|---|
| `release:active` | 지금 쓰는(다음 실행에 쓸) releaseId. 없으면 번들 |
| `release:checkedAt` | 마지막 manifest 확인 시각(ISO) |
| `release:appBuild` | 릴리스를 받았을 때의 앱 빌드 번호(iOS `CFBundleVersion`, Android `versionCode`) |
| `release:boots` | 연속으로 실행 직후 죽은 횟수(크래시 카운터) |
| `release:bad` | 크래시로 버린 releaseId(다시 받지 않는다) |

### 2.2 언제 확인하나
1. 앱이 켜지고 첫 화면이 뜬 뒤 5초.
2. 앞으로 나올 때 `release:checkedAt`이 24시간보다 오래됐으면.
- 요청: `GET manifest.json`(`If-None-Match` 사용). 안 바뀌었으면 304, 수백 바이트.
- 앱은 패치 일정을 몰라도 된다. 크론이 일정에 맞춰 올려 두면 다음 확인 때 받는다.

### 2.3 받기 (메인 스레드 밖)
1. `format ≠ 1` → 무시(번들 계속). `releaseId`가 `release:active`나 `release:bad`와 같으면 끝.
2. 15개를 **전부** 받는다(gzip 합계 약 250KB). 하나씩 받아 `sha256`·`size` 확인 → 임시 폴더(`<releaseId>.tmp/`).
3. **두 로케일 모두** `GameData(locale:url:)`로 디코드해 본다(`GameData` 생성자가 그대로 검증기다). 실패하면 임시 폴더를 지우고 끝.
4. 새 데이터의 프리웜 목록(`PrewarmChains`) 중 이미지 캐시에 없는 것만 조용히 받는다(동시 4개, 실패는 무시 — 다음에 `topUp`이 채운다).
5. 임시 폴더 → `<releaseId>/`로 이름 바꾸기(원자적) → `release:active = releaseId`, `release:appBuild = 지금 빌드 번호`. 이전 릴리스 폴더는 다음 실행이 성공한 뒤 지운다.
- **지금 실행 중인 화면은 바꾸지 않는다.** 다음 콜드 스타트에 적용된다(드래프트 도중 데이터가 바뀌는 일이 없다).

### 2.4 부팅 때 고르기 (`DataRelease.load(locale) → GameData?`, 동기)
1. `release:appBuild ≠ 지금 빌드 번호`(앱이 업데이트됨) → 릴리스 폴더·키를 지우고 `nil`(새 번들이 이긴다).
2. `release:boots ≥ 2` → 그 릴리스를 `release:bad`에 적고 지운 뒤 `nil`.
3. `release:active`가 있으면 `release:boots += 1` → 그 폴더로 `GameData(locale:url:)`. 던지면 폴더를 지우고 `nil`.
4. 앱이 10초 살아 있으면 `release:boots = 0`.
- `nil`이면 지금처럼 `GameData.bundled`. 번들까지 실패하면 지금처럼 `fatalError`(번들은 빌드 때 검증된다).
- 로케일을 바꾸면 같은 릴리스 폴더에서 다른 로케일을 읽는다(15개를 전부 받는 이유).

## 3. 프리웜 플래그 — 설치 화면이 다시 뜨지 않게 (X-73)

지금: `prewarm:done:<ddragonVersion>`이 없으면 첫 실행 설치 화면(SetupScreen)을 띄운다. 원격 데이터로 `ddragonVersion`이 오르면 다음 실행에 설치 화면이 앱을 덮고 473개를 다시 받는다.
바꾼 뒤:
- 버전 없는 키 `prewarm:done`을 하나 더 둔다. 프리웜이 끝날 때와 `topUp`이 끝날 때 **둘 다** 쓴다.
- `isFirstRun = prewarm:done 없음 && prewarm:done:<지금 ddragonVersion> 없음` → 설치 화면은 정말 처음 설치했을 때만.
- 버전이 바뀐 경우는 §2.3-4에서 미리 받아 두었고, 놓친 것은 기존 `topUp`이 화면 뒤에서 조용히 채운다.
- 기존 사용자(이미 `prewarm:done:16.16.1`이 있음)는 첫 실행에 `prewarm:done`도 써 준다.

## 4. 크론 — 언제 갱신하나 (S-10 — `.github/workflows/data-sync.yml`, `scripts/data-watch/`)

### 4.1 라이엇 패치 일정에 맞춘다
- 일정표 `scripts/data-watch/patch-schedule.json`:
  ```json
  { "source": "https://support.riotgames.com/en-us/league-of-legends/gameplay/patch-schedule-league-of-legends",
    "patches": [ { "patch": "26.24", "date": "2026-12-09" } ] }
  ```
  날짜는 라이엇 표(미국 서부 시간 날짜)를 그대로 옮긴다. 한국 서버는 같은 날짜 06:00~11:00 KST 점검으로 적용된다.
- 패치일을 D라고 하면 **D+1·D+2·D+7, 13:17 KST**에 수집한다.
  | 날 | 이유 |
  |---|---|
  | D+1 | D 당일엔 DDragon이 아직 없는 경우가 많다(한국이 미국보다 먼저 패치). 티어리스트(dtodo) 새 패치 통계가 다음 날부터 잡힌다. 칼바람 증강 다음 날 핫픽스 |
  | D+2 | DDragon이 이틀까지 늦는 경우 |
  | D+7 | 미드 패치(밸런스 중간 수정) + 일주일 쌓인 티어리스트 표본 |
- GitHub 크론은 날짜 목록을 못 받으므로 매일 `17 4 * * *`(UTC = 13:17 KST)에 깨어나 첫 단계 `isRunDay(today, schedule)`만 보고, 아니면 몇 초 만에 끝난다.
- 일정표에 오늘 이후 날짜가 없으면(다음 해 일정 미공개) **매주 목요일**을 실행일로 보고, 이슈 "다음 해 패치 일정표 갱신"을 연다(열린 게 있으면 다시 안 연다). 마지막 날짜가 30일 안으로 다가와도 미리 연다.
- 일정 밖 긴급 핫픽스는 수동 실행(`workflow_dispatch`).

### 4.2 실행일에 하는 일
1. 감지: DDragon `versions.json[0]` vs `data/version.json` / CDragon 증강 목록 해시 / 티어리스트는 매번 새로 받는다.
2. 바뀐 것만 기존 스크립트 실행(`scripts/fetch-data/*`, 증강 태깅·위키 패치 스크립트). `version.json.patch`는 DDragon 버전에서 유도(16.24.1 → 26.24).
3. 검사(`check-augment-data` 등) + 검수 페이지 재생성(`.agents/skills/augment-check/SKILL.md`).
4. PR(base **main**, 브랜치 `data/auto`, 이미 열려 있으면 그 브랜치를 갱신). 본문 = 바뀐 파일·검사 출력·새 증강 id.
   - 티어리스트 파일(`tierlist*.json`)만 바뀜 + CI 통과 → 자동 머지
   - 그 밖 → 라벨 `data:review`, 사람이 PR에서 설명·스냅샷 테스트를 고쳐 머지
5. main에 `data/` 변경이 들어가면 `deploy-web.yml`이 웹 빌드 + §1 발행 → Pages.
- PR·자동 머지는 이 저장소로 범위를 좁힌 fine-grained PAT로 한다(`GITHUB_TOKEN`으로 만든 PR·머지는 다른 워크플로를 띄우지 않는다).
- 외부 출처(위키·dtodo)가 데이터센터 IP를 막아 실패하면 멈추지 않고 PR 본문에 "미확인"으로 적고 `data:review`.

## 5. 웹
웹은 런타임에 받지 않는다. 같은 배포에 데이터가 들어가므로 페이지를 다시 열면 새 데이터다.
