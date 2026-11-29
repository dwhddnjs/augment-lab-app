---
id: A-06a
title: 셸·탭·라우터·스텁
wave: W0
status: done
depends: A-01, A-03, A-04a, A-07, A-12a
owns: native/android/app/src/main/java/com/augmentlab/app/shell/, native/android/app/src/test/java/com/augmentlab/app/shell/
stubs: native/android/app/src/main/java/com/augmentlab/app/draft/DraftPresenter.kt (→ A-06b), native/android/app/src/main/java/com/augmentlab/app/draft/CloseDraft.kt (→ A-06b), native/android/app/src/main/java/com/augmentlab/app/boot/Boot.kt (→ A-06c), native/android/app/src/main/java/com/augmentlab/feature/home/HomeScreen.kt (→ A-20), native/android/app/src/main/java/com/augmentlab/feature/buildlist/BuildListScreen.kt (→ A-21), native/android/app/src/main/java/com/augmentlab/feature/builddetail/BuildDetailScreen.kt (→ A-22), native/android/app/src/main/java/com/augmentlab/feature/launch/ModeSelectOverlay.kt (→ A-23), native/android/app/src/main/java/com/augmentlab/feature/launch/ChampionSelectScreen.kt (→ A-23), native/android/app/src/main/java/com/augmentlab/feature/aram/screen/AramScreen.kt (→ A-25b), native/android/app/src/main/java/com/augmentlab/feature/itemselect/ItemSelectScreen.kt (→ A-28), native/android/app/src/main/java/com/augmentlab/feature/custom/screen/CustomScreen.kt (→ A-29d), native/android/app/src/main/java/com/augmentlab/feature/tierlist/list/TierlistScreen.kt (→ A-30), native/android/app/src/main/java/com/augmentlab/feature/tierlist/list/TopTierSection.kt (→ A-30), native/android/app/src/main/java/com/augmentlab/feature/tierlist/champion/TierlistChampionScreen.kt (→ A-31), native/android/app/src/main/java/com/augmentlab/feature/mypage/MyPageScreen.kt (→ A-32), native/android/app/src/main/java/com/augmentlab/feature/datamanage/DataManageScreen.kt (→ A-33)
spec: app-shell.md §1~§4·§7, design-system.md §2.10, android-mapping.md
rn: src/app/_layout.tsx, src/app/(tabs)/**, src/components/navigation/{app-tabs,custom-tabs,stack-screen-options}.tsx
ios: docs/migration/ios/I-06a-shell-router.md
---

# A-06a 셸·탭·라우터·스텁

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
앱 뼈대와 화면 이동 계약을 만든다. **모든 피처 진입 View를 시그니처 고정 스텁으로 먼저 만들어** W2 작업이 서로 기다리지 않게 한다.

## 체크리스트
> iOS 체크리스트를 Compose 용어로 고쳐 썼다. Android는 iOS 26 시스템 탭 경로가 없고 CustomTabBar 하나다(android-mapping §4).
- [x] `MainActivity`(A-00 스텁 인수): AppSettings·GameDataStore·BuildStore 생성, `ProvideAppSettings`(테마), `Analytics.start`, `Boot.start`, 딥링크(`onCreate`·`onNewIntent`), `onStart`/`onStop` → 분석
- [x] `Route`(전 라우트 + 파라미터 타입 `AramParams`·`ItemSelectParams` 등) + `augmentlab://` URL 파싱(방어적) + 테스트
- [x] `Router`(Compose 스냅샷 상태)
    - 탭 선택, 탭별 스택
    - 시트(챔피언 선택·티어리스트 챔피언), 모드 선택 오버레이
    - `startDraft` / `pushItems`는 `DraftPresenter`(A-06b)에 위임
    - `back`, `selectTab`, 시스템 뒤로가기(§6)
- [x] 탭: CustomTabBar(§2.10) — 티어리스트 아이콘은 MI `bar-chart`(RN과 같은 외곽선 막대, I-41-05)
- [x] 탭별 스택: 큰 제목(`LargeTopAppBar` + 스크롤 접힘), 뒤로 tint accent, 그림자 없음, 뒤로 버튼 화살표만. push/pop 가로 슬라이드, 화면 상태는 `SaveableStateHolder`로 보존
- [x] 화면 표시 → `Analytics.trackScreen` (app-shell §7의 문자열 그대로)
- [x] **스텁 생성**(시그니처 고정, 본문은 화면 이름 Text). 파일 목록은 frontmatter `stubs`. 만든 뒤에는 각 작업이 소유한다.
- [x] 드래프트 스텁 3개(칼바람·아이템·커스텀)에는 임시 버튼 "저장(가짜 id)"·"나가기"를 넣어 `CloseDraft`를 부르게 한다. A-06b 흐름 확인용이고, 각 피처 작업이 지운다.
- [x] `CloseDraft`·`DraftPresenter`는 시그니처만 있는 스텁으로 만든다(구현은 A-06b).

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-06a` → 소유 경로 밖 변경 없음(스텁 제외)
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 탭 3개와 `+`: RN 26 미만 탭바(`custom-tabs.tsx`)와 같은 모양이다 — 제스처 내비·3버튼 내비 둘 다
- [ ] 큰 제목이 스크롤에 따라 접힌다(홈·티어리스트·마이페이지·내 빌드)
- [ ] `adb shell am start -a android.intent.action.VIEW -d augmentlab://build/abc`로 빌드 상세 스텁이 열린다(탭바 없음)
- [ ] 시스템 뒤로가기: 오버레이 → 시트 → 스택 pop → (홈 아닌 탭이면) 홈 탭 → 앱 종료 순

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-06a-shell-router.md`
- iOS 승격 후보:
  - 없음. 공용 파일은 건드리지 않았다.
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-05 탭바 티어리스트 아이콘: 티어리스트 탭 아이콘이 RN은 외곽선 막대(비활성)인데 네이티브는 채운 막대다(4가지 설정 모두).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- ✅ 반영됨(2026-11-30, `native/promote-manifest`) — **`AndroidManifest.xml`** (소유 작업 없음, A-00 완료) — 한 번에 고친다:
  1. `<application>` 안 `<meta-data android:name="io.sentry.auto-init" android:value="false" />` — **안 넣으면 시작 시 크래시 가능**(A-07 승격 후보와 같은 건). DSN 없이 자동 초기화가 `IllegalArgumentException`을 던진다.
  2. `MainActivity`에 `android:launchMode="singleTask"` — 지금(standard)은 앱이 떠 있을 때 딥링크를 열면 Activity가 하나 더 쌓인다(새 Router, 분석 SDK 재설정). singleTask면 기존 Activity의 `onNewIntent`로 들어온다(이미 처리함).
- ✅ 반영됨(2026-11-30, `native/promote-manifest`) — **`app/MainActivity.kt` 삭제** (A-00 소유, 완료) — Manifest는 `.app.shell.MainActivity`를 가리킨다. `com.augmentlab.app.MainActivity`는 쓰이지 않는 중복 스텁이다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · 셸·라우터·스텁 완료
**브랜치**: dev 위. 파라미터 타입(`GameMode`·`BuildHeadliner`·`HeadlinerId`)과 `BuildStore` 때문에 A-04a·A-12a를 먼저 끝냈다 → frontmatter `depends`에 더했다. 라우트·라우터 테스트 경로를 `owns`에 더했다(소유 작업 없던 경로).

**한 일**
- `app/shell/` 6개: `MainActivity` · `Route`(딥링크 파싱) · `Router` · `RootView`(`AppRoot`·`ShellTheme`·스택·헤더·시트) · `CustomTabBar`
- 스텁 16개(frontmatter `stubs`): Draft 2 · Boot 1 · 피처 진입 화면 13
- 테스트: `RouteTest` 4개(iOS `Route.selfCheck` 항목 + 인코딩 안 된 JSON), `RouterTest` 6개(뒤로가기 순서·시스템 뒤로·탭별 스택·탭바 숨김·딥링크·모드 선택→시트). `make build`·`make test` 통과.

**고정한 계약** — 피처는 `val router = LocalRouter.current`로 받아 아래만 부른다.
- 이동: `push(StackRoute.Builds | Build(id, saved) | Data)` · `presentChampionSelect(LaunchMode, headliner)` · `presentTierlistChampion(key)` · `showModeSelect()` · `startDraft(Draft.Aram(AramParams) | Draft.Custom(championId))` · `pushItems(ItemSelectParams)` · `selectTab(AppTab.Home | Tierlist | MyPage)` · `back()` · `dismissSheet()`
- 드래프트 닫기: `router.closeDraft.openBuild(id)` · `router.closeDraft.confirmExit(title, message, cancel, ok)` (구현은 A-06b)
- 전역 데이터: `LocalGameData.current`(현재 로케일 `GameData`, 로케일이 바뀌면 새 값) · `LocalBuildStore.current` · `LocalAppSettings.current`(A-03) · `LocalPalette.current`(A-01)
- 스텁 시그니처
  - 인자 없음: `HomeScreen()` · `BuildListScreen()` · `TierlistScreen()` · `TopTierSection()` · `MyPageScreen()` · `DataManageScreen()` · `ModeSelectOverlay()`
  - 인자 있음: `BuildDetailScreen(id, saved)` · `ChampionSelectScreen(mode, headliner)` · `TierlistChampionScreen(key)` · `AramScreen(params)` · `ItemSelectScreen(params)` · `CustomScreen(championId)`
- A-06b가 채울 자리: `DraftPresenter(router)` — `start` · `pushItems` · `close` · `confirm` · `screenName: String?` · `@Composable Content()`(셸이 루트 맨 위에 그린다)
- A-06c가 채울 자리: `Boot.start(context, settings)`(onCreate에서 화면 전에) · `BootOverlay()`(루트 맨 위)

**설계 메모**
- 내비게이션 라이브러리 없이 Router 상태(탭별 `SnapshotStateList<StackEntry>`)를 직접 그린다 — iOS Router와 계약이 같고, 드래프트를 같은 화면 트리 위에 얹기 쉽다. 맨 위 한 칸만 `AnimatedContent`로 그리고 화면 상태는 `SaveableStateHolder`가 들고 있다.
  - push = 오른쪽에서 슬라이드, pop = 반대. `push(route, animated = false)`는 전환 없이(CloseDraft.openBuild). 판정은 `StackEntry.key`(push마다 증가) 비교.
  - 예측 뒤로가기 애니메이션은 없다(BackHandler). 홈 루트에서만 시스템 기본(앱 종료 애니메이션).
- 빌드 상세는 현재 탭 스택에 push 하고 탭바를 뺀다(iOS와 같음). 헤더·인셋은 화면(A-22) 몫이라 셸 헤더를 그리지 않는다.
- 헤더: M3 `LargeTopAppBar`(접힘 56 · 펼침 112) / `TopAppBar`(56). 큰 제목 32/40/700(`TypeStyle.Title`), 접힌 제목 17/22/600. 색은 스크롤해도 `surface.base` 그대로(그림자 없음). M3 기본 펼침 152는 iOS 큰 제목보다 훨씬 높아서 줄였다.
- `ShellTheme`: Material 컴포넌트(시트·AlertDialog·Switch…)가 팔레트 색을 쓰도록 `MaterialTheme` colorScheme을 팔레트로 채웠다. `bodyLarge` = RN body라 `Text` 기본값이 그대로 RN `ThemedText`다.
- 시트: `ModalBottomSheet` 전체 높이(`skipPartiallyExpanded`), 손잡이 없음, 위 모서리 `Radius.xl`. 아래로 스와이프·바깥 탭·뒤로가기 → `dismissSheet()`. 코드로 닫으면(`router.back()`) 내려가는 애니메이션 없이 사라진다.
- 탭바 높이: RN처럼 80 안에 하단 인셋을 넣되, 3버튼 내비(48dp)에서 `+` 원(56)이 넘치지 않게 내용 높이는 최소 56.

**주의점**
- **ModalBottomSheet는 별도 창이다.** `DraftPresenter.Content()`는 루트 트리에 그려져 시트 **아래**에 깔린다. A-06b는 드래프트를 띄울 때 시트를 닫거나(`router.dismissSheet()`), 드래프트를 전체 화면 Dialog 창으로 띄워야 한다. RN은 나가기·저장 모두 시트까지 닫으므로 시트를 먼저 닫아도 결과는 같다.
- `status.sh diff A-06a`는 스텁 16개를 owns 밖으로 잡는다 — frontmatter `stubs`대로 의도한 것이다.
- 프로세스가 죽었다 살아나면 Router 상태(탭·스택)는 처음으로 돌아간다(저장 안 함).
- 스텁 탭 루트는 큰 제목 접힘을 볼 수 있게 40줄 `LazyColumn`이다. 홈 스텁에 내 빌드·빌드 abc·챔피언 선택, 마이페이지에 데이터 관리, 티어리스트에 챔피언 266 이동 버튼이 있다.
- 드래프트는 A-06b 전까지 뜨지 않는다(`DraftPresenter` 본문이 비어 있다). 챔피언 선택 스텁의 "시작"을 눌러도 아무 일이 없는 게 정상이다.
- 승격 후보(Manifest 2줄·중복 MainActivity 삭제) 참고. Sentry 줄은 앱 실행 전에 넣는 것을 권한다.

**사용자가 볼 것**: 위 **사용자 확인** 4줄. `+` → 모드 선택 → 챔피언 시트 → 스와이프로 닫기, 티어리스트 탭 → 챔피언 266 시트도 함께 본다.
