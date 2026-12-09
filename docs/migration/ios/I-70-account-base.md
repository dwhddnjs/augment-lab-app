---
id: I-70
title: iOS 서버 연동 기반 — API·키체인·계정 상태·셸 연결 지점
wave: C0
status: done
depends: S-00
owns: native/ios/AugmentLab/Infra/Account/, native/ios/AugmentLab/App/Shell/, native/ios/AugmentLab/Features/MyPage/, native/ios/AugmentLab/PrivacyInfo.xcprivacy, native/ios/Config/, native/ios/AugmentLab.xcodeproj/project.pbxproj
spec: api.md §0·§2, auth.md §1·§6, server/README.md §스텁 계약
app: A-70, W-70
stubs: native/ios/AugmentLab/UI/Account/AccountSection.swift (→ I-71), native/ios/AugmentLab/Infra/Sync/SyncService.swift (→ I-72), native/ios/AugmentCore/Sources/AugmentCore/Data/DataRelease.swift (→ I-73), native/ios/AugmentLab/Infra/DataUpdate/DataUpdater.swift (→ I-73)
---

# I-70 iOS 서버 연동 기반 — API·키체인·계정 상태·셸 연결 지점

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션의 선점·보드·자동 머지 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 SPM 의존성 금지.

## 목표
서버와 말할 수 있는 바닥(API 클라이언트·토큰 보관·계정 상태)을 만들고, 앱 셸에 로그인·동기화·원격 데이터의 **연결 지점을 스텁으로 박아 둔다**. 이후 I-71·72·73은 셸을 건드리지 않고 자기 폴더만 채운다.

## 체크리스트
- [x] `Infra/Account/ApiClient.swift` — `URLSession`, `API_URL`(Info.plist), JSON 인코딩, `Authorization: Bearer`, 오류 `{error:{code}}` → `ApiError(code, status)`, 401이면 `AccountStore.signOut(local: true)`, `Retry-After` 노출
- [x] `Infra/Account/SessionKeychain.swift` — `auth.md` §1(service `com.augmentlab.session`, `AfterFirstUnlockThisDeviceOnly`), 읽기·쓰기·삭제
- [x] `Infra/Account/AccountStore.swift` — `@Observable`, `state: .signedOut | .signedIn(AccountUser)`, `token`, `signIn(Session)`, `signOut(local:)`(서버 logout은 local=false일 때만, 실패해도 진행), `deleteAccount() async throws`. 부팅 때 키체인에서 복원
- [x] 스텁(시그니처 고정, `server/README.md` §스텁 계약): `UI/Account/AccountSection.swift`(빈 뷰 → I-71), `Infra/Sync/SyncService.swift`(`start()`·`onBuildsChanged()`·`onForeground()`·`onBackground()`·`flush() async`·`reset()` 빈 구현 → I-72), `AugmentCore/.../Data/DataRelease.swift`(`static func load(locale:) -> GameData?` 항상 nil → I-73), `Infra/DataUpdate/DataUpdater.swift`(`start()`·`onForeground()` 빈 구현 → I-73)
- [x] `App/Shell/AugmentLabApp.swift` — AccountStore·SyncService·DataUpdater 생성·environment 주입, `GameDataStore(locale:load:)`에 `{ DataRelease.load(locale: $0) ?? (try GameData.bundled(locale: $0)) }`, scenePhase → `sync.onForeground/onBackground`·`updater.onForeground`, 부팅 뒤 `updater.start()`·`sync.start()`
- [x] `Features/MyPage/MyPageScreen.swift` — 맨 위 섹션 자리에 `AccountSection()` 한 줄
- [x] `native/ios/Config/AugmentLab.entitlements`(`com.apple.developer.applesignin = [Default]`) + pbxproj `CODE_SIGN_ENTITLEMENTS`(Debug·Release). 앱 폴더 밖(Config)에 둬서 동기화 폴더가 리소스로 복사하지 않게
- [x] `Config/Info.plist` — `API_URL`(Release = 운영 주소. Debug도 운영 주소, 스킴 환경 변수 `API_URL`이 있으면 그것), `NSAppTransportSecurity.NSAllowsLocalNetworking = true`(로컬 서버 확인용)
- [x] `PrivacyInfo.xcprivacy` — 수집 데이터에 이메일 주소·사용자 ID(앱 기능, 추적 아님) 추가
- [x] 단위 테스트가 가능한 부분(오류 JSON 해석)은 순수 함수로 빼서 `AugmentCore`가 아니라 앱 쪽이면 생략하고 진행 기록에 이유

## 사용자 확인
- [ ] 앱이 평소처럼 켜지고 마이페이지에 변화가 없다(스텁 단계)

## 완료 기준
- [x] `make -C native/ios build && make -C native/ios test` 통과(시뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko:en:)`, 색·간격은 디자인 토큰만
- [x] `bash docs/migration/status.sh diff I-70` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 서버 연동 기반 — API·키체인·계정 저장소·스텁 4개·셸 연결

**한 일**
- `Infra/Account/ApiClient.swift`: `ApiError(status, code, retryAfter)`(+ `parse` — `{error:{code}}` 아니면 `http_<status>`, 429만 Retry-After), `ApiConfig.baseURL`(Info.plist `API_URL`, DEBUG는 스킴 환경 변수 `API_URL`이 있으면 그것, 비면 nil), `ApiClient.send(method, path, body:) → Data`·`request<T: Decodable>`. URLSession 실패 → `0 network`, 주소 없음 → `0 not_configured`. **401은 보낸 토큰 = 지금 토큰일 때만** 로컬 로그아웃
- `Infra/Account/SessionKeychain.swift`: service `com.augmentlab.session`, account `session`, `AfterFirstUnlockThisDeviceOnly`. read·write(update → 없으면 add)·delete
- `Infra/Account/AccountStore.swift`: `@MainActor @Observable`, `state: .signedOut(expired:) | .signedIn(AccountUser)`, `token`, `signIn(AccountSession)`, `signOut(local:) async`(서버 실패해도 진행), `deleteAccount() async throws`(성공 때만 지움), `dismissExpired()`, `api`. 부팅 때 키체인에서 복원. 지우는 건 키체인 세션·UserDefaults `sync:state`뿐 — 빌드는 남는다
  - 타입 이름은 앱 모듈 충돌 규칙 때문에 `AccountSession`·`AccountUser`·`AccountState`(스텁 계약의 `Session`)
- 스텁: `UI/Account/AccountSection`(EmptyView → I-71), `Infra/Sync/SyncService`(`@Observable`, `init(account:builds:)`, start·onBuildsChanged·onForeground·onBackground·`flush() async`·reset → I-72), `AugmentCore/Data/DataRelease.load(locale:) -> GameData?`(항상 nil → I-73), `Infra/DataUpdate/DataUpdater`(start·onForeground → I-73)
- `AugmentLabApp`: `GameDataStore(locale:) { try DataRelease.load(locale: $0) ?? GameData.bundled(locale: $0) }`, AccountStore·SyncService·DataUpdater 생성, 루트에 `.environment(account)`·`.environment(sync)`, scenePhase `.active` → `sync.onForeground()`·`updater.onForeground()`, `.background` → `sync.onBackground()`, init 끝에 `updater.start()`·`sync.start()`
- `MyPageScreen`: `List` 맨 위에 `AccountSection()`
- `Config/AugmentLab.entitlements`(`com.apple.developer.applesignin = [Default]`) + pbxproj Debug·Release `CODE_SIGN_ENTITLEMENTS`. 시뮬레이터 빌드의 `.xcent`에 들어간 것 확인
- `Config/Info.plist`: `API_URL` **빈 문자열**(자리표시로 남의 DuckDNS 이름을 두면 이메일·토큰이 거기로 간다 → S-50), `NSAppTransportSecurity.NSAllowsLocalNetworking = true`
- `PrivacyInfo.xcprivacy`: 이메일 주소·사용자 ID(연결됨, 추적 아님, 앱 기능)

**확인**
- `make build`(시뮬레이터)·`make test`(AugmentCore 95개) 통과. 빌드 산출물 Info.plist의 `API_URL` 빈 값·ATS 로컬 허용 확인. 시뮬레이터는 띄우지 않았다(사용자가 본다)
- 단위 테스트 없음: 오류 해석·계정 저장소가 앱 타깃(키체인·URLSession)에 있고 앱 타깃엔 테스트 타깃이 없다. 같은 로직을 Android(A-70)·웹(W-70)이 테스트한다

**공개 API (I-71·I-72·I-73)**
- `@Environment(AccountStore.self) var account` → `account.state`, `let s: AccountSession = try await account.api.request("POST", "/v1/auth/email/verify", body: …)` → `account.signIn(s)`
- 로그아웃: `@Environment(SyncService.self) var sync` → `await sync.flush(); await account.signOut()`(auth.md §6)

**주의점**
- **기기 빌드·아카이브는 App ID `com.augmentlab`에 Sign in with Apple을 켜야 서명된다**(Xcode 자동 서명이 켜 주거나, Developer 콘솔에서 — `docs/server/setup-accounts.md` §5). 다음 출시 전에 확인
- `sync:state`는 UserDefaults에 둔다고 보고 지운다 — I-72가 다른 곳에 두면 `AccountStore.clear`도 맞춰야 한다(승격 후보)
- 구글은 `ASWebAuthenticationSession`의 완료 핸들러로 돌아오므로 iOS는 딥링크 라우트가 필요 없다(Android만 `Route.Auth`)

