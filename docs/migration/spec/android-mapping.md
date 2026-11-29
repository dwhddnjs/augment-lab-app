# Android 매핑 — iOS(SwiftUI)에서 Android(Compose)로 옮길 때 바뀌는 것만

정답지는 여전히 다른 spec 파일과 RN 원본이다. 이 문서는 **플랫폼 차이로 바뀌는 자리**만 정한다. 여기 없는 것은 spec 그대로 만든다.
A-00에서 정했다. 바꾸려면 이 파일을 고치는 직렬 작업으로 한다.

## 1. 경로·패키지

루트: `native/android/app/src/main/java/com/augmentlab/` (테스트: `app/src/test/java/com/augmentlab/`)

| iOS | Android 패키지 | 비고 |
|---|---|---|
| `AugmentCore/Sources/AugmentCore/<X>/` | `core/<x>/` | 순수 Kotlin(android.* import 금지) → JVM 단위 테스트 |
| `AugmentCore/Tests/AugmentCoreTests/<X>/` | 테스트 `core/<x>/` | JUnit4. 데이터 JSON은 저장소 `src/`에서 직접 읽는다(`DataAssetsTest` 참고) |
| `AugmentLab/Design/` | `ui/design/` | 토큰. 색·숫자 리터럴은 여기만 |
| `AugmentLab/Infra/<X>/` | `infra/<x>/` | |
| `AugmentLab/App/{Shell,Draft,Boot}/` | `app/{shell,draft,boot}/` | |
| `AugmentLab/UI/Glass/` | `ui/surface/` | glass 대신 §3 폴백 |
| `AugmentLab/UI/<X>/` | `ui/<x>/` | cards, headliner, items, builds, common |
| `AugmentLab/Features/<X>/` | `feature/<x>/` | 소문자 한 단어: home, buildlist, builddetail, launch, aram, itemselect, custom, tierlist, mypage, datamanage |

- 경계 규칙은 iOS와 같다. `feature.*`끼리 import 금지, 공유는 `ui.*`·`core.*`로 올린다.
- Kotlin은 패키지가 나뉘어 iOS의 "private 타입 이름 충돌" 문제는 없다. 그래도 `internal`로 충분한 것은 `internal`.
- 번역: 파일 상단 `private val L = L10n(ko = mapOf(...), en = mapOf(...))` → `L.t(locale)("키")`, en 폴백(A-03이 만든다).

## 2. 리소스 이름

| 종류 | iOS | Android |
|---|---|---|
| 이미지 | `Image("augment-card-frame-gold")` | `painterResource(R.drawable.augment_card_frame_gold)` — `<폴더>_<파일>`, `-`→`_` |
| 로고 | `brand-logo` | `R.drawable.brand_logo` |
| 데이터 | 번들 `Data/x.json` | `context.assets.open("data/x.json")` |
| 아이콘 폰트 | `Resources/Fonts/*.ttf` | `R.font.material_community_icons`, `R.font.material_icons`, 코드포인트 `assets/glyphmaps/*.json` |

## 3. 아이콘

- MaterialCommunityIcons는 RN과 같은 TTF를 코드포인트로 그린다(iOS와 같음). 헬퍼 `Icon(Mci("refresh"), size)`는 A-01.
- SF Symbol 자리는 **MCI 글리프**로 바꾼다(Material Icons 라이브러리를 따로 넣지 않는다). 탭바는 RN 26 미만 탭바와 같은 MaterialIcons.

| SF Symbol | MCI | 쓰는 곳 |
|---|---|---|
| `xmark` | `close` | 닫기 버튼(드래프트·시트) |
| `checkmark` | `check` | 선택 표시 |
| `chevron.right` | `chevron-right` | MoreLink, SettingsRow |
| `chevron.left` / 뒤로 | `arrow-left` | 상단 바 뒤로(시스템 뒤로가기와 별개) |
| `list.bullet` | `format-list-bulleted` | 픽 현황 |
| `square.grid.2x2.fill` | `view-grid` | 그리드 보기 |
| `slider.horizontal.3` | `tune-variant` | 커스텀 설정 |
| `plus` | `plus` | |
| `circle.lefthalf.filled` | `circle-half-full` | 마이페이지 테마 |
| `globe` | `web` | 언어 |
| `externaldrive` | `harddisk` | 데이터 관리 |
| `info.circle` | `information-outline` | 앱 정보 |
| `gamecontroller` | `gamepad-variant-outline` | |
| `chevron.left.forwardslash.chevron.right` | `code-tags` | 오픈소스 |
| `envelope` | `email-outline` | 문의 |
| `square.and.arrow.up` | `tray-arrow-up` | 내보내기 |
| `square.and.arrow.down` | `tray-arrow-down` | 가져오기 |
| `trash` | `trash-can-outline` | 초기화 |
| 탭 `house` · `chart.bar` · `person.crop.circle` | MaterialIcons `home` · `bar-chart` · `account-circle` | CustomTabBar |

## 4. glass·표면

- iOS 26 미만 폴백 디자인이 기준이다(`glass-button-fallback.tsx`, `custom-tabs.tsx`).
- `GlassSurface` → 단색 `surface.raised` + hairline 테두리. API 31+에서만 뒤 배경 블러(`Modifier.blur`는 내용 블러라 안 맞다 — 뒤를 흐리려면 `RenderEffect`를 배경 레이어에 건다). 31 미만은 단색.
- `.buttonStyle(.glass)` → 원형/캡슐 단색 버튼, 눌림 opacity 0.7(공용 `PressedOpacity`, A-10).
- 탭바: CustomTabBar(Compose). 시스템 NavigationBar(Material) 모양을 쓰지 않는다.

## 5. 시트·모달·메뉴

| iOS | Android |
|---|---|
| `.sheet` + detents (챔피언 선택, 티어리스트 챔피언) | `ModalBottomSheet`(Material3), `skipPartiallyExpanded`는 spec의 detent에 맞춘다. 전체 높이 시트는 전체 화면 Dialog/route |
| `.fullScreenCover` (드래프트) | 별도 화면(nav route) — §7 회전 |
| `confirmationDialog` / Alert (빌드 삭제 등) | Material3 `AlertDialog` |
| `Menu` / Picker(menu) | `DropdownMenu` |
| Picker segmented | `SingleChoiceSegmentedButtonRow` |
| Toggle | `Switch` |
| List insetGrouped | `LazyColumn` + 둥근 그룹 카드(`surface.raised`), 행 구분선 직접 |

## 6. 시스템 뒤로가기 (`BackHandler`)

| 위치 | 동작 |
|---|---|
| 드래프트(칼바람·커스텀·아이템 선택) | 종료 확인 다이얼로그 → 확인 시 iOS `CloseDraft`와 같은 닫기 계약 |
| 시트·모달·다이얼로그 | 닫기 |
| 스택(빌드 목록·상세·데이터 관리) | pop |
| 탭 루트 | 홈이 아니면 홈 탭으로, 홈이면 앱 종료(기본 동작) |

예측 뒤로가기(predictive back)는 Compose 기본 동작에 맡긴다. 드래프트에서는 확인 다이얼로그가 먼저라 애니메이션을 끈다.

## 7. edge-to-edge·회전

- `enableEdgeToEdge()`(A-00 스텁에 있음). 인셋은 `WindowInsets.safeDrawing`/`systemBars`로 화면마다 처리한다. iOS `safeAreaInset`·`bottomTabInset` 자리.
- 상태바 아이콘 색: 라이트/다크 테마를 따른다. 드래프트(항상 어두운 배경)는 밝은 아이콘 고정.
- 회전: Activity `requestedOrientation`. 기본 `SCREEN_ORIENTATION_PORTRAIT`, 드래프트 진입 시 `SENSOR_LANDSCAPE`, 닫을 때 세로로. `configChanges`로 Activity 재생성을 막았다(Manifest).
  - iOS 교훈: 드래프트 닫기에서 빈 화면이 잠깐 보이거나 회전 순서가 꼬이는 문제가 있었다(I-06b·I-40 진행 기록). 회전과 화면 제거의 순서는 A-06b에서 정하고, 모든 닫기 경로가 그 한 함수를 지나게 한다.
- 가로 드래프트에서는 시스템 바를 숨긴다(`WindowInsetsControllerCompat.hide(systemBars)`, 스와이프로 잠시 표시).

## 8. 저장·백업·햅틱·기타

- 설정: SharedPreferences(키 이름은 iOS UserDefaults·RN AsyncStorage와 같다). 빌드: 앱 파일 `builds:v1`(JSON 모양 같음 — 백업 호환).
- 백업 내보내기: `ACTION_CREATE_DOCUMENT`(`application/json`) 기본, 공유 인텐트는 보조. 가져오기: `ACTION_OPEN_DOCUMENT`. Compose에서는 `rememberLauncherForActivityResult`.
- 이미지: Coil 3 + 디스크 캐시. 프리웜은 `ImageLoader.enqueue`로(A-05).
- 햅틱: `LocalHapticFeedback` 또는 `View.performHapticFeedback(HapticFeedbackConstants.*)`. iOS 가벼운 탭 = `CONTEXT_CLICK`/`VIRTUAL_KEY`, 성공 = `CONFIRM`(30+), 미만은 `VIRTUAL_KEY`.
- 리뷰 요청: Play In-App Review(`ReviewManagerFactory`), iOS `requestReview`와 같은 시점.
- 폰트: 시스템(Roboto). iOS의 굵기·크기 값은 sp로 그대로 쓴다(pt = dp/sp).
- 분석: PostHog 화면 이름은 iOS와 같은 문자열. 크래시: Sentry(매핑 업로드는 A-43).
