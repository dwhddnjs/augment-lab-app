<div align="center">

<img src="docs/readme/icon.png" width="112" alt="증강 연구소 아이콘" />

# 증강 연구소 · Augment Lab

**리그 오브 레전드 칼바람 나락(아수라장) 증강·아이템 빌드 시뮬레이터 + 챔피언 티어리스트**

게임에 들어가기 전에 증강 4번과 아이템 6칸을 미리 굴려 보는 iOS · Android 앱 · 웹

<a href="https://apps.apple.com/kr/app/id6783073993"><img src="https://img.shields.io/badge/App_Store-다운로드-0D96F6?style=for-the-badge&logo=appstore&logoColor=white" alt="App Store에서 다운로드" /></a>
<a href="https://play.google.com/store/apps/details?id=com.porcana"><img src="https://img.shields.io/badge/Google_Play-다운로드-34A853?style=for-the-badge&logo=googleplay&logoColor=white" alt="Google Play에서 다운로드" /></a>
<a href="https://augmentlab.pages.dev"><img src="https://img.shields.io/badge/웹-augmentlab.pages.dev-F38020?style=for-the-badge&logo=cloudflarepages&logoColor=white" alt="웹에서 열기" /></a>

<img src="https://img.shields.io/badge/iOS_26-Liquid_Glass-000000?logo=apple&logoColor=white" alt="iOS 26 Liquid Glass" />
<img src="https://img.shields.io/badge/SwiftUI-iOS_17+-F05138?logo=swift&logoColor=white" alt="SwiftUI iOS 17+" />
<img src="https://img.shields.io/badge/Jetpack_Compose-Android_8.0+-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Android 8.0+" />
<img src="https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />

<br /><br />

<img src="docs/readme/home.png" width="24%" alt="빌드 보관함" />
<img src="docs/readme/build-detail.png" width="24%" alt="빌드 상세" />
<img src="docs/readme/tierlist.png" width="24%" alt="티어리스트" />
<img src="docs/readme/tierlist-champion.png" width="24%" alt="챔피언 상세" />

</div>

<br />

## 어떤 앱인가요

**칼바람 나락: 아수라장**은 판마다 증강을 4번 고르고, 무작위로 정해지는 **헤드라이너**가 그 판의 규칙을 바꾸는 모드입니다.
"이 챔피언으로 프리즘 증강이 뜨면 뭘 고르지?", "이 증강엔 어떤 아이템이 맞지?"는 실제로 게임에 들어가야만 알 수 있었습니다.

증강 연구소는 게임과 **같은 확률, 같은 규칙**으로 증강 드래프트를 재현하고, 고른 증강에 아이템을 얹어 **합산 스탯**까지 계산한 뒤 빌드로 저장합니다.
칼바람 통계 기반 **티어리스트**도 함께 있어서, 어떤 챔피언을 하고 어떤 증강을 노릴지 앱 하나에서 정할 수 있습니다.

| 칼바람 증강 | 챔피언 | 칼바람 아이템 | 헤드라이너 | 언어 |
| :---: | :---: | :---: | :---: | :---: |
| **233**개 | **172**명 | **111**개 | **9**종 | 한국어 · English |

<br />

## 주요 기능

### 1. 증강 드래프트 시뮬레이터

<img src="docs/readme/draft.png" width="100%" alt="증강 드래프트: 가로 화면, 프리즘 카드 3장과 HEARTSTEEL 스티커" />

- 라운드마다 실버 30% · 골드 30% · 프리즘 40% 확률로 **등급 하나를 굴리고**, 같은 등급 카드 3장을 보여줍니다. 게임과 같은 방식입니다.
- 카드마다 **리롤 1회**. 전환 증강(골드·프리즘·혼돈), 판도라의 상자처럼 고르면 다른 증강으로 바뀌는 특수 증강도 규칙대로 처리합니다.
- 카드가 뒤집히며 등장하고, 고를 때와 리롤할 때마다 연출이 붙습니다. 지금까지 고른 증강은 오른쪽 **픽 현황 드로어**에서 확인합니다.

### 2. 헤드라이너 9종

<img src="docs/readme/headliners.png" width="100%" alt="헤드라이너 등장 연출: HEARTSTEEL, 커맨드 라인, 펜타킬, 열혈 팬" />

판마다 헤드라이너가 무작위로 정해지고, 등장 연출이 끝나면 그 헤드라이너의 규칙이 드래프트에 그대로 적용됩니다.
규칙은 게임 클라이언트 문자열(`kiwi_goh_*`)을 1차 근거로 옮겼습니다.

<details>
<summary><b>헤드라이너별 드래프트 규칙</b></summary>
<br />

| 헤드라이너 | 드래프트에서 달라지는 점 |
| --- | --- |
| K/DA | 4라운드를 마친 뒤 보너스 증강을 한 번 더 고른다 |
| 펜타킬 | 증강 앞뒤로 Q/W/E/R 스킬 강화 카드를 고른다 (아래 이미지) |
| HEARTSTEEL | 매 라운드 카드 2장에 멤버 스티커가 붙고, 고르면 추가 효과가 쌓인다 |
| 커맨드 라인 | 실버·골드만 나오고, 매 라운드 첫 리롤이 그 카드를 한 등급 올린다. 프리즘은 이 리롤로만 얻는다 |
| 열혈 팬 | 레벨 제한이 21로 오르고, 21레벨 보상으로 증강을 한 번 더 고른다 |
| 디스코 | 결과에 골드 +1,000 |
| True Damage · 귀염둥이 카페 · 꿀벌 | 효과 설명 표시 |

<img src="docs/readme/pentakill.png" width="100%" alt="펜타킬 헤드라이너의 스킬 강화 카드" />

</details>

### 3. 아이템 선택 & 합산 스탯

<img src="docs/readme/items.png" width="100%" alt="아이템 선택: 역할군 필터와 합산 스탯 패널" />

- 칼바람 상점에서 살 수 있는 아이템만 나오고, 전사·원거리딜러·암살자·마법사·탱커·서포터·신발 **역할군 필터**로 골라 6칸을 채웁니다.
- 아이템을 고를 때마다 챔피언 기본 스탯에 아이템 스탯이 **실시간으로 더해지고**, 늘어난 만큼이 `(+3100)`처럼 따로 표시됩니다.

### 4. 커스텀 모드

<img src="docs/readme/custom.png" width="100%" alt="커스텀 모드: 증강·아이템을 끌어다 담는 화면" />

뽑기 없이 전체 증강·아이템 중에서 **길게 눌러 오른쪽 패널로 끌어다 담는** 자유 조합 모드입니다. 등급 필터와 검색을 지원하고, 설정에서 퀵 모드를 켜면 탭 한 번으로 담깁니다.

### 5. 빌드 보관함

<p>
<img src="docs/readme/champion-select.png" width="24%" alt="챔피언 선택" />
&nbsp;
<img src="docs/readme/build-stats.png" width="24%" alt="빌드 상세: 합산 스탯" />
</p>

- 챔피언 선택은 역할군 필터와 네이티브 검색바를 쓰고, **초성 검색**(`ㅇㅅㅇ` → 야스오)도 됩니다.
- 완성한 빌드는 날짜별로 쌓이고, 상세 화면에서 헤드라이너·증강·아이템·합산 스탯을 다시 볼 수 있습니다.
- 상세 화면의 챔피언 배너는 당기면 확대되고, 올리면 패럴랙스로 접힙니다.

### 6. 칼바람 티어리스트

<p>
<img src="docs/readme/tierlist-champion-items.png" width="24%" alt="챔피언 상세: 아이템 빌드" />
</p>

- 챔피언을 S~D 티어로 나누고 승률·픽률을 함께 보여줍니다. 데이터는 패치마다 갱신합니다.
- 챔피언을 누르면 **희귀도별 추천 증강**(증강마다 S~C 등급), 아이템 빌드 순서, 상황별 아이템, 소환사 주문이 나옵니다.

### 7. 설정 · 백업

<p>
<img src="docs/readme/mypage.png" width="24%" alt="마이페이지" />
&nbsp;
<img src="docs/readme/data-manage.png" width="24%" alt="데이터 관리" />
</p>

- 테마(시스템·라이트·다크)와 언어(한국어·English)를 바꿀 수 있습니다. 화면은 iOS 설정 앱과 같은 SwiftUI 리스트로 만들었습니다.
- 계정 없이 기기에만 저장하고, 대신 빌드와 설정을 `.alab` 파일로 **백업·복원**할 수 있습니다.

<br />

## 기술적으로 신경 쓴 점

### 두 플랫폼 모두 네이티브로
- 처음에는 Expo(React Native)로 만들었고, 지금은 **iOS = SwiftUI, Android = Jetpack Compose**로 다시 만든 앱입니다. 두 앱은 같은 데이터 파일을 읽고 동작을 똑같이 맞춥니다. 마지막 RN 코드는 태그 `rn-final`에 있습니다.
- iOS 26에서는 **Liquid Glass** 탭바와 글래스 버튼을 쓰고, iOS 26 미만에서는 커스텀 탭바와 불투명 버튼으로 바뀝니다 ([`RootView.swift`](native/ios/AugmentLab/App/Shell/RootView.swift), [`GlassButton.swift`](native/ios/AugmentLab/UI/Glass/GlassButton.swift)). Android는 iOS 26 미만 디자인을 기준으로 합니다.
- 드래프트·아이템·커스텀 화면은 **가로 고정**이고 나머지는 세로입니다 ([`OrientationLock.swift`](native/ios/AugmentLab/App/Draft/OrientationLock.swift)).
- 색·간격·반경은 모두 디자인 토큰(iOS [`Design/`](native/ios/AugmentLab/Design), Android `ui/design/`)에서 가져옵니다. 색 값이나 숫자를 코드에 직접 쓰지 않습니다.

### 게임 규칙은 UI 없는 모듈로 분리하고 단위 테스트로 검증한다
확률·전환·헤드라이너 규칙은 UI와 떨어진 순수 모듈(iOS `AugmentCore` Swift 패키지, Android `core/`)에 있습니다. 두 플랫폼의 테스트는 같은 기대값과 저장소의 실제 데이터로 돌아갑니다. 기대값은 원래 RN 함수를 실행해 뽑은 값이라, 다시 만들면서 규칙이 바뀌지 않았음을 보장합니다.

| 규칙 | iOS | Android |
| --- | --- | --- |
| 등급 확률 (30/30/40) · 전환 증강 · 판도라의 상자 | [`Transmute.swift`](native/ios/AugmentCore/Sources/AugmentCore/Aram/Transmute.swift) | [`AramRules.kt`](native/android/app/src/main/java/com/augmentlab/core/aram/AramRules.kt) |
| 헤드라이너 9종 | [`HeadlinerRules.swift`](native/ios/AugmentCore/Sources/AugmentCore/Headliners/HeadlinerRules.swift) | [`HeadlinerRules.kt`](native/android/app/src/main/java/com/augmentlab/core/headliners/HeadlinerRules.kt) |
| 빌드 저장 · 백업 형식 | [`BuildStore.swift`](native/ios/AugmentCore/Sources/AugmentCore/Storage/BuildStore.swift) · [`Backup.swift`](native/ios/AugmentCore/Sources/AugmentCore/Backup/Backup.swift) | [`BuildStore.kt`](native/android/app/src/main/java/com/augmentlab/core/storage/BuildStore.kt) · [`Backup.kt`](native/android/app/src/main/java/com/augmentlab/core/backup/Backup.kt) |

### 데이터는 빌드할 때 받는다
- 챔피언·아이템은 **Data Dragon**, 증강 아이콘과 ID 매핑은 **CommunityDragon**, 티어리스트는 **aram.gg** 통계를 씁니다.
- 통계 API는 비공식이라 **앱이 실행 중에 호출하지 않습니다.** 빌드할 때만 받아 [`data/`](data)에 JSON으로 저장하고, 응답이 반쯤 깨져 있으면 기존 데이터를 덮어쓰지 않도록 sanity 가드를 둡니다 ([`fetch-tierlist.ts`](scripts/fetch-data/fetch-tierlist.ts)). 두 앱은 이 JSON을 빌드할 때 번들에 넣습니다.
- 합산 스탯에 쓰는 수치는 아이템 설명의 `<stats>` 태그를 파싱해 만듭니다 ([`parse-item-stats.mjs`](scripts/parse-item-stats.mjs)).
- 데이터를 바꿀 때마다 원본과 앱 데이터를 나란히 비교하는 **검수 페이지**(`docs/index.html`)를 다시 만들어 함께 커밋합니다.

### 첫 실행 경험
- 아이콘은 CDN에서 받아 옵니다. 그래서 처음 설치했을 때 증강·챔피언·아이템 아이콘을 **동시에 12개씩 받아 디스크 캐시에 미리 저장**하고 진행률을 보여줍니다. 이후에는 아이콘이 깜빡이지 않습니다 ([`PrewarmService.swift`](native/ios/AugmentLab/Infra/Images/PrewarmService.swift)).
- 데이터 버전이 바뀌면 캐시를 다시 채웁니다.
- RN 버전에서 업데이트한 사용자는 첫 실행에 기존 빌드·설정을 새 저장소로 옮깁니다 ([`AsyncStorageImport.swift`](native/ios/AugmentCore/Sources/AugmentCore/Migration/AsyncStorageImport.swift)).

### 구조와 작업 방식
- 화면끼리는 서로 참조하지 않습니다. 공유가 필요하면 공용 UI나 순수 로직으로 올립니다.
- 사용자에게 보이는 문구는 화면 파일 안의 `{ ko, en }` 사전으로 언어를 나누고, 키가 없으면 영어를 씁니다.
- 기능을 만들기 전에 **계획 문서**([`docs/plans`](docs/plans))를 먼저 쓰고, 동작이 바뀌는 변경은 **시뮬레이터에서 직접 실행해 본 기록**([`docs/verification`](docs/verification))을 남깁니다.
- 네이티브 전환은 화면·공용 UI 단위의 작업 문서([`docs/migration`](docs/migration))로 쪼개 여러 세션이 나눠 진행했습니다. 웹도 같은 방식으로 진행합니다([`docs/migration/web`](docs/migration/web)).

<br />

## 기술 스택

| 영역 | iOS | Android |
| --- | --- | --- |
| UI | SwiftUI (iOS 17+, iOS 26 Liquid Glass) | Jetpack Compose · Material 3 (Android 8.0+) |
| 순수 로직 · 테스트 | `AugmentCore` Swift 패키지 · Swift Testing | `core/` · JUnit |
| 이미지 | SDWebImageSwiftUI (디스크 캐시 · 프리페치) | Coil |
| 분석 · 크래시 | PostHog · Sentry | PostHog · Sentry |
| 데이터 | Data Dragon · CommunityDragon · aram.gg (빌드할 때 Node 스크립트로 수집) | 〃 |
| 배포 | App Store | Google Play |

웹([augmentlab.pages.dev](https://augmentlab.pages.dev), [`web/`](web)): TanStack Start(React 19 · Vite) 정적 프리렌더 · CSS 변수 토큰(앱 토큰 1:1) · Vitest · Playwright · Cloudflare Pages.

<br />

## 프로젝트 구조

```
native/
├── ios/          # SwiftUI 앱 + AugmentCore (순수 로직 Swift 패키지)
└── android/      # Compose 앱 (core · feature · ui · app · infra)
web/              # 웹 (TanStack Start 정적 사이트 — core · feature · ui · app · infra · seo)
data/             # 세 플랫폼이 함께 읽는 JSON (증강 · 챔피언 · 아이템 · 헤드라이너 · 티어리스트)
scripts/          # 데이터 수집 · 파싱 · 검수 페이지 생성
docs/             # 계획 문서 · 검증 기록 · 네이티브 전환 작업 · 데이터 검수 페이지
```

<br />

## 실행

```bash
make -C native/ios build       # iOS 시뮬레이터 빌드 (Xcode 필요 · native/ios/AugmentLab.xcodeproj)
make -C native/ios test        # AugmentCore 단위 테스트
make -C native/android build   # Android debug APK (Android Studio로는 native/android 를 연다)
make -C native/android test    # JVM 단위 테스트

npm --prefix web ci            # 웹 의존성 (처음 한 번)
npm --prefix web run dev       # 웹 개발 서버 — 포트는 워크트리마다 다름(출력에 주소)
npm --prefix web test          # 웹 단위 테스트 (Vitest)
npm --prefix web run build     # 정적 프리렌더 → web/dist/client
npm --prefix web run e2e       # Playwright (build 뒤, Cloudflare Pages 로컬 서버로)
```

### 데이터 갱신

Node 22.18 이상만 있으면 됩니다(설치할 패키지 없음 — `.ts` 스크립트도 `node`가 바로 실행).

| 명령 | 하는 일 |
| --- | --- |
| `node scripts/fetch-data/fetch-ddragon.ts` | DDragon 최신 챔피언·아이템·스킬 → `data/{champions,items}.*.json`, `data/version.json` → 아이템 `stats` 재파싱 → 검수 페이지(`docs/index.html`) 재생성 |
| `node scripts/parse-item-stats.mjs` | 아이템 설명의 `<stats>` 를 파싱해 `stats` 재생성 (`fetch-ddragon.ts` 가 자동으로 이어 실행) |
| `node scripts/fetch-data/fetch-tierlist.ts` | 칼바람 티어리스트 → `data/tierlist*.json` |
| `node scripts/check-augment-data.mjs` | 증강 데이터 자체 점검 |

증강 데이터 패치 절차와 검수 페이지는 [`.agents/skills/augment-check/SKILL.md`](.agents/skills/augment-check/SKILL.md) 참고. 구조·코딩 규칙은 [`CLAUDE.md`](CLAUDE.md) 참고.

<br />

---

<sub>증강 연구소는 Riot Games가 제작·후원·승인하지 않은 비공식 앱입니다. League of Legends 및 Riot Games는 Riot Games, Inc.의 상표 또는 등록 상표입니다.</sub>
