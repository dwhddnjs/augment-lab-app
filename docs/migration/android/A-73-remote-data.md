---
id: A-73
title: Android 원격 데이터 적용·프리웜 플래그·증강 아이콘 주소
wave: C1
status: done
depends: A-70
owns: native/android/app/src/main/java/com/augmentlab/core/data/, native/android/app/src/test/java/com/augmentlab/core/data/, native/android/app/src/main/java/com/augmentlab/infra/data/, native/android/app/src/main/java/com/augmentlab/infra/images/, native/android/app/src/test/java/com/augmentlab/infra/images/
spec: data-release.md §1~§3
app: I-73, W-73
---

# A-73 Android 원격 데이터 적용·프리웜 플래그·증강 아이콘 주소

> 시작 전에 `docs/migration/README.md` §세션 규칙, `spec/android-mapping.md`, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 Gradle 의존성 금지(HTTP는 `HttpURLConnection`, 브라우저는 `ACTION_VIEW` Intent).

## 목표
I-73과 같은 동작(`filesDir/data-release/`).

## 체크리스트
- [x] `core/data/DataRelease.kt` — 스텁 채우기, 매니페스트 모델, sha256, 빌드 번호(`versionCode`)·크래시 카운터 규칙. JVM 테스트(I-73과 같은 항목)
- [x] `infra/data/DataUpdater.kt` — 5초 뒤·포그라운드 24시간, 받기 → 검증 → 임시 폴더 → 프리웜 미리 받기(Coil 기본 싱글턴 `enqueue`) → 이름 바꾸기
- [x] `infra/images/Prewarm.kt` — 버전 없는 `prewarm:done`, `isFirstRun` 규칙
- [x] 증강 `iconUrl` — 모델 선택 필드, `Cdn`에 표 등록, `augmentImageUrls` 맨 앞. `PrewarmChainsTest`의 체인 길이 가정만 갱신

## 사용자 확인
- [ ] (발행 뒤) 앱 재시작 시 새 데이터, 깜빡임·설치 화면 없음

## 완료 기준
- [x] `make -C native/android build && make -C native/android test` 통과(에뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko = …, en = …)`, 색·간격은 `ui/design` 토큰만
- [x] `bash docs/migration/status.sh diff A-73` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · DataRelease·DataUpdater·프리웜 플래그·iconUrl

**한 일**
- `core/data/DataRelease.kt` — `DataRelease(filesDir, appBuild = BuildConfig.VERSION_CODE)`(MainActivity 호출 그대로)
  - 상태는 `filesDir/data-release/state/`의 파일 저장소(`FileKeyValueStore`), 키는 명세 그대로 `release:*` + 보조 `release:etag`. 생성자가 Context 없이 불려서 SharedPreferences 대신 파일로 했다
  - `load(locale)` §2.4: 첫 호출(부팅)에 옛 폴더·남은 임시 폴더 정리 → 빌드 번호가 다르면 버림 → `boots ≥ 2`면 `release:bad` → 카운터 +1 → 디코드(던지면 폴더 지우고 null)
  - 고른 릴리스를 이 프로세스에 고정: 로케일을 바꿔 다시 읽어도 같은 릴리스. 실행 중에 새 것을 받아 둬도 화면 데이터가 안 바뀐다
  - `stage(manifest, download)`: format 1·id·파일 이름(`^[a-z0-9][a-z0-9.-]*\.json$`, 경로 `/data/v1/`) 검사로 폴더 밖 쓰기를 막는다 → 크기·sha256 → `<id>.tmp/` → 두 로케일 `GameData` 디코드. 틀리면 임시 폴더 삭제·null
  - `commit`: 이름 바꾸기 → `appBuild`·`boots=0`·`active`. `markHealthy()`: boots=0. `ReleaseManifest.parse`·`sha256Hex`
- `infra/data/DataUpdater.kt`
  - 계기: 5초 뒤 확인, 10초 뒤 `markHealthy`, `onForeground`는 `release:checkedAt` 24시간 + 도는 중이면 건너뜀
  - 받기: `HttpURLConnection`, `If-None-Match`, `https://augmentlab.pages.dev/data/v1/…`, 15초 타임아웃 → stage → `PrewarmService.prepare` → commit
  - ETag는 끝까지 성공했거나 이미 아는 릴리스일 때만 저장한다(도중 실패가 304로 영영 건너뛰지 않게)
- `infra/images/Prewarm.kt`: 버전 없는 `prewarm:done`. `isFirstRun` = 둘 다 없음. 첫 프리웜·`topUp` 끝에 둘 다 쓰고, 기존 사용자(버전 플래그만)는 시작할 때 채워 준다. `PrewarmService.prepare(context, data)` = 새 데이터 체인 중 캐시에 없는 것만 동시 4개(실패 무시). 작업자 함수는 파일 안 `fetchChains`로 꺼냈다
- 증강 `iconUrl`
  - `Augment.iconUrl`(선택)을 GameData가 읽을 때 `Cdn.registerAugmentIcons`로 표에 넣는다. `/`로 시작하면 `DATA_ORIGIN`을 붙인다
  - `augmentImageUrls`가 표에 있으면 맨 앞에 붙인다. 시그니처는 그대로, 앱에 넣은 10개는 여전히 빈 목록
  - `PrewarmChainsTest`: 체인 3개, 또는 우리 CDN이 앞인 4개

**테스트**: `DataReleaseTest` 9개(저장소 data/ 15개를 릴리스로)
- 매니페스트 디코드
- 받기·적용·두 로케일, 해시·크기 불일치, 디코드 실패, 경로 조작·format·id
- 앱 업데이트면 버림, 크래시 2번이면 bad
- 실행 중 고정 + 다음 부팅 정리, 디스크 파일 깨짐

여기에 `CdnTest` +1(iconUrl 맨 앞). `make -C native/android build`·`test` 통과. 에뮬레이터는 안 띄웠다

**주의점**
- `iconUrl` 표는 전역(정적)이라 뒤에서 새 릴리스를 검사할 때도 채워진다 — 같은 아이콘의 더 나은 주소가 앞에 붙는 것뿐이라 그대로 둠
- 크래시로 버리면 이전 릴리스가 아니라 번들로 간다(옛 폴더는 다음 부팅 때 이미 지워진다 — 명세 §2.4와 같은 결과)

