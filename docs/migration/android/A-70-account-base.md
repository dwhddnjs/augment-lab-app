---
id: A-70
title: Android 서버 연동 기반 — API·토큰 보관·계정 상태·셸 연결 지점
wave: C0
status: done
depends: S-00
owns: native/android/app/src/main/java/com/augmentlab/infra/account/, native/android/app/src/test/java/com/augmentlab/infra/account/, native/android/app/src/main/java/com/augmentlab/app/shell/, native/android/app/src/main/java/com/augmentlab/feature/mypage/, native/android/app/build.gradle.kts, native/android/app/src/debug/
spec: api.md §0·§2, auth.md §1·§6, server/README.md §스텁 계약
app: I-70, W-70
stubs: native/android/app/src/main/java/com/augmentlab/ui/account/AccountSection.kt (→ A-71), native/android/app/src/main/java/com/augmentlab/infra/sync/SyncService.kt (→ A-72), native/android/app/src/main/java/com/augmentlab/core/data/DataRelease.kt (→ A-73), native/android/app/src/main/java/com/augmentlab/infra/data/DataUpdater.kt (→ A-73)
---

# A-70 Android 서버 연동 기반 — API·토큰 보관·계정 상태·셸 연결 지점

> 시작 전에 `docs/migration/README.md` §세션 규칙, `spec/android-mapping.md`, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 Gradle 의존성 금지(HTTP는 `HttpURLConnection`, 브라우저는 `ACTION_VIEW` Intent).

## 목표
I-70과 같은 바닥과 연결 지점. 이후 A-71·72·73은 셸을 건드리지 않는다.

## 체크리스트
- [x] `infra/account/ApiClient.kt` — `HttpURLConnection` + kotlinx.serialization(이미 있음), IO 디스패처, Bearer, 오류 → `ApiError(code, status)`, 401 → `AccountStore.signOut(local = true)`
- [x] `infra/account/AccountStore.kt` — `StateFlow<AccountState>`, 토큰은 앱 전용 SharedPreferences 키 `session`(`auth.md` §1), `signIn`·`signOut(local)`·`deleteAccount()`
- [x] 단위 테스트(JVM): 오류 JSON 해석, Session 직렬화
- [x] 스텁(`server/README.md` §스텁 계약): `ui/account/AccountSection.kt`(빈 컴포저블 → A-71), `infra/sync/SyncService.kt`(빈 구현 → A-72), `core/data/DataRelease.kt`(`fun load(locale): GameData?` 항상 null → A-73), `infra/data/DataUpdater.kt`(빈 구현 → A-73)
- [x] `app/shell/MainActivity.kt` — 위 객체 생성, `GameDataStore(locale) { DataRelease.load(it) ?: GameData(it, assets…) }`, `onStart`→`sync.onForeground()`·`updater.onForeground()`, `onStop`→`sync.onBackground()`, 부팅 뒤 `start()`
- [x] `app/shell/Route.kt`·`Router.kt` — `augmentlab://auth?ticket=…|error=…`를 계정 콜백으로 분기(기존 딥링크 라우트·`RouteTest` 유지), `onNewIntent`에서도. 받은 ticket은 `AccountStore`가 들고 있는 대기 중 verifier와 짝지어 A-71이 교환
- [x] `feature/mypage/MyPageScreen.kt` — 맨 위 섹션 자리에 `AccountSection()` 한 줄
- [x] `build.gradle.kts` — `buildFeatures.buildConfig = true`, `buildConfigField("String", "API_URL", …)`(release·debug 모두 운영 주소, Gradle 속성 `-PapiUrl=`이 있으면 debug에 그것)
- [x] `src/debug/` — 로컬 서버 확인용 network security config(`10.0.2.2` 평문 허용, debug 빌드만)

## 사용자 확인
- [ ] 앱이 평소처럼 켜지고 마이페이지에 변화가 없다(스텁 단계)

## 완료 기준
- [x] `make -C native/android build && make -C native/android test` 통과(에뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko = …, en = …)`, 색·간격은 `ui/design` 토큰만
- [x] `bash docs/migration/status.sh diff A-70` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 서버 연동 기반 — API·계정 저장소·스텁 4개·셸 연결

**한 일**
- `infra/account/ApiClient.kt`: `ApiError(status, code, retryAfter)`(+ `ApiError.parse` — `{error:{code}}` 아니면 `http_<status>`, 429만 Retry-After), `HttpTransport`(막히는 전송, 기본 `UrlConnectionTransport` 15초/30초, 테스트는 람다), `ApiClient.request(method, path, body: JsonElement?) → JsonElement?`(IO 디스패처, Bearer, 204는 null, IOException → `0 network`, 주소 없음 → `0 not_configured`). **401은 보낸 토큰 = 지금 토큰일 때만** 로컬 로그아웃
- `infra/account/AccountStore.kt`: `Session`·`SessionUser`(@Serializable), `account: StateFlow<AccountState>`(`SignedOut(expired)` / `SignedIn(user)`), `signIn`·`suspend signOut(local)`(서버 실패해도 진행)·`suspend deleteAccount()`(성공 때만 지움)·`dismissExpired()`·`token()`·`api`. 저장은 앱 전용 SharedPreferences(`augmentlab`, 설정과 같은 파일)의 `session`. 지우는 건 `session`·`sync:state`뿐 — 빌드는 남는다. `LocalAccountStore`(CompositionLocal)
  - 구글 왕복용: `pendingVerifier`(A-71이 브라우저 열기 전에 둔다), `authCallback: StateFlow<AuthCallback?>` + `receive`·`consumeAuthCallback`
- 스텁: `ui/account/AccountSection.kt`(빈 컴포저블 → A-71), `infra/sync/SyncService.kt`(`SyncService(account, builds, kv)` — start·onBuildsChanged·onForeground·onBackground·`suspend flush`·reset → A-72), `core/data/DataRelease.kt`(`DataRelease(dir: File).load(locale)` 항상 null → A-73), `infra/data/DataUpdater.kt`(`DataUpdater(context)` start·onForeground → A-73)
- `MainActivity`: 위 객체를 만들고 `GameDataStore { release.load(it) ?: 번들 }`, `onStart` → `sync.onForeground()`·`updater.onForeground()`, `onStop` → `sync.onBackground()`, 부팅 뒤 `start()` 둘, `LocalAccountStore` 제공, `router.onAuthCallback = account::receive`
- `Route.Auth(AuthCallback)` — `augmentlab://auth?ticket=…|error=…`(둘 다 없으면 null). `Router.open`은 마이페이지 탭으로 가서 `onAuthCallback`. `onNewIntent`는 기존 `open(intent)` 경로를 그대로 탄다
- `MyPageScreen` 맨 위에 `AccountSection()` 한 줄
- `build.gradle.kts`: `buildConfig = true`, `API_URL` 기본 **빈 문자열**(자리표시로 남의 DuckDNS 이름을 두면 이메일·토큰이 거기로 간다 → S-50에서 실제 주소). debug만 `-PapiUrl=`이 있으면 그 값
- `src/debug/`: `networkSecurityConfig` — `10.0.2.2`·`localhost`만 평문 허용(debug 빌드에만 합쳐진다)
- 테스트 12개(`infra/account`): 오류 해석·Session 직렬화(모르는 필드 무시, 세 키만)·저장/복원/깨진 값·Bearer/JSON/204·네트워크/주소 없음/실패 응답·로그아웃(서버 실패에도, 빌드 남김)·로컬 로그아웃·탈퇴 실패/성공·401 expired + 요청 도중 계정이 바뀐 경우·콜백 받기/소비·딥링크 파싱·Router가 마이페이지로 가서 콜백. `RouteTest`는 owns 밖이라 딥링크 테스트를 `infra/account/AuthRouteTest.kt`에 뒀다

**확인**
- `make build`·`make test`(실패 0)·`./gradlew :app:assembleRelease`(R8) 통과. 에뮬레이터는 띄우지 않았다(사용자가 본다)

**공개 API (A-71·A-72·A-73)**
- `val account = LocalAccountStore.current` → `account.account.collectAsState()`, `account.api.request("POST", "/v1/auth/email/verify", body)` → `Json.decodeFromJsonElement<Session>(…)` → `account.signIn(session)`
- 로그아웃 버튼: `sync.flush()` 뒤 `account.signOut()`(auth.md §6). A-71이 `SyncService`에 닿으려면 CompositionLocal이 필요할 수 있다 — 그땐 승격 후보로(지금 셸은 `LocalAccountStore`만 제공)

**주의점**
- `pendingVerifier`는 메모리에만(`ponytail:` 주석) — 브라우저에 있는 동안 프로세스가 죽으면 교환이 실패하고 다시 시도하게 된다
- `sync:state`는 같은 SharedPreferences 파일에 둔다고 보고 지운다 — A-72가 다른 곳에 두면 `AccountStore.clear`도 맞춰야 한다(승격 후보)

