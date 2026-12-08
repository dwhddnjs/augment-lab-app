---
id: I-70
title: iOS 서버 연동 기반 — API·키체인·계정 상태·셸 연결 지점
wave: C0
status: todo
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
- [ ] `Infra/Account/ApiClient.swift` — `URLSession`, `API_URL`(Info.plist), JSON 인코딩, `Authorization: Bearer`, 오류 `{error:{code}}` → `ApiError(code, status)`, 401이면 `AccountStore.signOut(local: true)`, `Retry-After` 노출
- [ ] `Infra/Account/SessionKeychain.swift` — `auth.md` §1(service `com.augmentlab.session`, `AfterFirstUnlockThisDeviceOnly`), 읽기·쓰기·삭제
- [ ] `Infra/Account/AccountStore.swift` — `@Observable`, `state: .signedOut | .signedIn(AccountUser)`, `token`, `signIn(Session)`, `signOut(local:)`(서버 logout은 local=false일 때만, 실패해도 진행), `deleteAccount() async throws`. 부팅 때 키체인에서 복원
- [ ] 스텁(시그니처 고정, `server/README.md` §스텁 계약): `UI/Account/AccountSection.swift`(빈 뷰 → I-71), `Infra/Sync/SyncService.swift`(`start()`·`onBuildsChanged()`·`onForeground()`·`onBackground()`·`flush() async`·`reset()` 빈 구현 → I-72), `AugmentCore/.../Data/DataRelease.swift`(`static func load(locale:) -> GameData?` 항상 nil → I-73), `Infra/DataUpdate/DataUpdater.swift`(`start()`·`onForeground()` 빈 구현 → I-73)
- [ ] `App/Shell/AugmentLabApp.swift` — AccountStore·SyncService·DataUpdater 생성·environment 주입, `GameDataStore(locale:load:)`에 `{ DataRelease.load(locale: $0) ?? (try GameData.bundled(locale: $0)) }`, scenePhase → `sync.onForeground/onBackground`·`updater.onForeground`, 부팅 뒤 `updater.start()`·`sync.start()`
- [ ] `Features/MyPage/MyPageScreen.swift` — 맨 위 섹션 자리에 `AccountSection()` 한 줄
- [ ] `native/ios/Config/AugmentLab.entitlements`(`com.apple.developer.applesignin = [Default]`) + pbxproj `CODE_SIGN_ENTITLEMENTS`(Debug·Release). 앱 폴더 밖(Config)에 둬서 동기화 폴더가 리소스로 복사하지 않게
- [ ] `Config/Info.plist` — `API_URL`(Release = 운영 주소. Debug도 운영 주소, 스킴 환경 변수 `API_URL`이 있으면 그것), `NSAppTransportSecurity.NSAllowsLocalNetworking = true`(로컬 서버 확인용)
- [ ] `PrivacyInfo.xcprivacy` — 수집 데이터에 이메일 주소·사용자 ID(앱 기능, 추적 아님) 추가
- [ ] 단위 테스트가 가능한 부분(오류 JSON 해석)은 순수 함수로 빼서 `AugmentCore`가 아니라 앱 쪽이면 생략하고 진행 기록에 이유

## 사용자 확인
- [ ] 앱이 평소처럼 켜지고 마이페이지에 변화가 없다(스텁 단계)

## 완료 기준
- [ ] `make -C native/ios build && make -C native/ios test` 통과(시뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [ ] 사용자 노출 문구는 파일 상단 `L10n(ko:en:)`, 색·간격은 디자인 토큰만
- [ ] `bash docs/migration/status.sh diff I-70` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
