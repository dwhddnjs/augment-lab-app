---
id: A-70
title: Android 서버 연동 기반 — API·토큰 보관·계정 상태·셸 연결 지점
wave: C0
status: todo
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
- [ ] `infra/account/ApiClient.kt` — `HttpURLConnection` + kotlinx.serialization(이미 있음), IO 디스패처, Bearer, 오류 → `ApiError(code, status)`, 401 → `AccountStore.signOut(local = true)`
- [ ] `infra/account/AccountStore.kt` — `StateFlow<AccountState>`, 토큰은 앱 전용 SharedPreferences 키 `session`(`auth.md` §1), `signIn`·`signOut(local)`·`deleteAccount()`
- [ ] 단위 테스트(JVM): 오류 JSON 해석, Session 직렬화
- [ ] 스텁(`server/README.md` §스텁 계약): `ui/account/AccountSection.kt`(빈 컴포저블 → A-71), `infra/sync/SyncService.kt`(빈 구현 → A-72), `core/data/DataRelease.kt`(`fun load(locale): GameData?` 항상 null → A-73), `infra/data/DataUpdater.kt`(빈 구현 → A-73)
- [ ] `app/shell/MainActivity.kt` — 위 객체 생성, `GameDataStore(locale) { DataRelease.load(it) ?: GameData(it, assets…) }`, `onStart`→`sync.onForeground()`·`updater.onForeground()`, `onStop`→`sync.onBackground()`, 부팅 뒤 `start()`
- [ ] `app/shell/Route.kt`·`Router.kt` — `augmentlab://auth?ticket=…|error=…`를 계정 콜백으로 분기(기존 딥링크 라우트·`RouteTest` 유지), `onNewIntent`에서도. 받은 ticket은 `AccountStore`가 들고 있는 대기 중 verifier와 짝지어 A-71이 교환
- [ ] `feature/mypage/MyPageScreen.kt` — 맨 위 섹션 자리에 `AccountSection()` 한 줄
- [ ] `build.gradle.kts` — `buildFeatures.buildConfig = true`, `buildConfigField("String", "API_URL", …)`(release·debug 모두 운영 주소, Gradle 속성 `-PapiUrl=`이 있으면 debug에 그것)
- [ ] `src/debug/` — 로컬 서버 확인용 network security config(`10.0.2.2` 평문 허용, debug 빌드만)

## 사용자 확인
- [ ] 앱이 평소처럼 켜지고 마이페이지에 변화가 없다(스텁 단계)

## 완료 기준
- [ ] `make -C native/android build && make -C native/android test` 통과(에뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [ ] 사용자 노출 문구는 파일 상단 `L10n(ko = …, en = …)`, 색·간격은 `ui/design` 토큰만
- [ ] `bash docs/migration/status.sh diff A-70` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
