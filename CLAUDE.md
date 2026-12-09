# CLAUDE.md

이 파일은 Claude Code(claude.ai/code)가 이 저장소에서 작업할 때 참고하는 가이드입니다.

네이티브 앱 두 개 — **iOS = SwiftUI(`native/ios`)**, **Android = Kotlin + Jetpack Compose(`native/android`)** — 와 **웹 = TanStack Start 정적 사이트(`web/`)**. 셋은 같은 데이터(`data/`)를 읽고 동작을 똑같이 맞춘다. **서버 = NestJS + PostgreSQL(`server/`)** 이 계정·빌드 동기화를 맡고, 게임 데이터는 웹 배포가 `/data/v1/`로 함께 발행해 앱이 출시 없이 받는다. RN(Expo) 앱은 R-01에서 지웠다(마지막 RN 코드는 태그 `rn-final`).

## 작업 ID(`I-xx`·`A-xx`·`R-xx`·`W-xx`·`S-xx`)

- 사용자가 작업 ID를 말하면 **먼저 `docs/migration/README.md`의 "세션 규칙"만 읽고** 지정된 작업 파일로 시작한다. 진행 상황: `bash docs/migration/status.sh`.
- `W-xx`(웹)는 `docs/migration/web/README.md`의 "웹에서 다른 점"도 읽는다(브랜치 `web/<ID>`, npm 명령).
- `S-xx`(서버)와 서버 연동 `I-7x`·`A-7x`·`W-7x`는 `docs/migration/server/README.md`도 읽는다(서버 브랜치 `server/<ID>`, 계약은 `docs/migration/spec/{api,auth,sync,data-release}.md`).
- 5시간 한도 97% 경고(`.claude/hooks/usage-guard.sh`)를 받으면 새 단계를 시작하지 않는다. 진행 기록 → 커밋 → push 후 멈춘다.

## 데이터 변경 — 시작 전 반드시 읽을 것

`data/`의 JSON을 수정·추가·삭제하면 → `.agents/skills/augment-check/SKILL.md`. 변경 때마다 검수 페이지(`docs/index.html`)를 재생성하고 함께 커밋.
데이터 PR은 **main 기준**으로만 연다(dev에서 `data/`를 고치지 않는다). main에 머지되면 앱 사용자에게 다음 실행 때 반영된다.

## 플랜 문서 저장

플랜모드로 작성한 계획 문서는 **매번** `docs/plans/<YYYY-MM-DD>-<주제>.md` 형식으로 저장할 것. 폴더가 없으면 생성.

## 검증 기록

런타임 동작이 바뀌는 변경은 시뮬레이터에서 직접 굴려 확인하고, 결과를 `docs/verification/<YYYY-MM-DD>-<주제>.md`에 남길 것. 절차·규칙은 `.agents/skills/verify/SKILL.md`와 `docs/verification/README.md` 참고(`/verify` 로도 실행). 컴파일·테스트 통과는 검증이 아니다 — 앱을 띄워 관찰한 것만 기록한다. 스크린샷은 커밋하지 않는다(글로 적고, 보여줄 땐 Artifact).

## 공통 원칙

- **i18n**: 글로벌 서비스이므로 모든 사용자 노출 텍스트는 로케일 분기(`ko`·`en`). 파일 상단 사전에 두고 키 누락 시 en 폴백. 데이터(챔피언·아이템·증강 이름)는 로케일별 JSON에서 이미 분기된다.
- **디자인 토큰만**: 색·간격·반경·타이포는 토큰(iOS `AugmentLab/Design/`, Android `ui/design/`)만 쓴다. 색·숫자 리터럴 하드코딩 금지.
- **경계**: 화면(feature)끼리 참조 금지. 공유가 필요하면 공용 UI나 순수 로직(core)으로 올린다.
- **새 의존성(SPM·Gradle)을 함부로 추가하지 않는다.**

## 명령어

```bash
make -C native/ios build         # 시뮬레이터용 빌드(derivedData = 저장소 루트 .build/ios)
make -C native/ios test          # AugmentCore 단위 테스트(swift test, Swift Testing)
make -C native/ios clean         # 빌드 캐시 삭제(워크트리마다 5~7GB)

make -C native/android build     # debug APK
make -C native/android test      # JVM 단위 테스트(core 로직이 저장소 JSON을 그대로 읽는다)
make -C native/android release   # 서명 AAB — keystore.properties 필요, 절차는 native/android/RELEASE.md

npm --prefix web ci              # 웹 의존성(처음 한 번). 새 npm 패키지는 W-00에서만 추가
npm --prefix web run dev         # 웹 개발 서버 — 포트는 워크트리마다 다름(출력에 주소, web/aliases.ts ports)
npm --prefix web test            # Vitest — core 로직이 저장소 JSON을 그대로 읽는다
npm --prefix web run build       # 정적 프리렌더 → web/dist/client (Android 에셋을 public/으로 먼저 복사)
npm --prefix web run e2e         # Playwright — build 뒤, wrangler pages dev(워크트리별 포트)로 띄워 검사

npm --prefix server ci           # 서버 의존성(처음 한 번). 새 npm 패키지는 S-01에서만 추가
npm --prefix server run db:up    # 개발 Postgres(docker compose 프로젝트 aal-dev, 워크트리마다 DB만 따로)
npm --prefix server run start:dev   # API 개발 서버 — 포트는 워크트리마다 다름(server/aliases.mts)
npm --prefix server test         # 단위(DB 없이) + 통합(실제 Postgres). Docker 없으면 PG_ADMIN_URL(server/README.md)

node scripts/fetch-data/fetch-ddragon.ts    # 패치 데이터 갱신 — data/*.json·검수 페이지를 고친다(Node 22.18+, 설치할 패키지 없음)
node scripts/fetch-data/fetch-tierlist.ts   # 칼바람 티어리스트 갱신
```

출시 절차: `native/ios/RELEASE.md`, `native/android/RELEASE.md`. 서버·웹 배포는 `main`에 머지하면 CD(`deploy-server.yml`·`deploy-web.yml`)가 한다 — **웹 수동 `npm run deploy` 금지**. VM 런북 `deploy/README.md`, 콘솔 작업 `docs/server/setup-accounts.md`.

## 데이터 (`data/`)

세 플랫폼이 함께 읽는 JSON 15개(증강·챔피언·챔피언 스킬·헤드라이너·아이템·티어리스트, `version.json`). `scripts/`가 DDragon·CDragon·통계 API에서 받아 만든다.

- iOS: 빌드 단계 "Copy Data JSON"(`Scripts/copy-data.sh`)이 번들 `Data/`로 복사한다. 목록은 `Scripts/data-files.xcfilelist`, 결과는 `data-outputs.xcfilelist` — **JSON 파일을 새로 만들면 둘 다 고친다.** 입력 목록에 있으니 JSON만 바뀌어도 다음 빌드에 다시 복사된다.
- Android: 빌드 태스크 `copyDataJson`(`app/build.gradle.kts`)이 `data/*.json`을 glob으로 골라 `assets/data/`에 넣는다 — 새 파일도 목록 수정 없이 들어간다.
- Web: 빌드 때 별칭 `@data`로 직접 import 한다(로케일별 청크). 복사 없음.
- 세 플랫폼의 단위 테스트가 저장소 JSON을 그대로 읽어 정합성을 본다.

## iOS 아키텍처 (`native/ios`)

```
native/ios/
├── AugmentCore/      # Swift 패키지 — UI 없는 순수 로직(데이터 모델·칼바람/커스텀 규칙·저장소·백업·이관). 테스트는 Tests/
├── AugmentLab/       # 앱 타깃(SwiftUI)
│   ├── App/          # 셸(탭·라우터)·부팅·드래프트 표시
│   ├── Features/     # 화면 단위
│   ├── UI/           # 두 개 이상 화면이 쓰는 공용 UI
│   ├── Design/       # 토큰(Palette·Spacing·Radius 등). 숫자·색 리터럴 대신 이것만 쓴다
│   ├── Infra/        # 이미지 로딩·분석·설정 저장 연결
│   ├── Resources/    # 폰트·InfoPlist 번역
│   └── Assets.xcassets # 앱에 넣는 이미지(증강 로컬 아이콘 augments-*, 헤드라이너 등)
├── Scripts/          # 빌드 단계 스크립트(copy-data.sh 등)
└── Config/           # Info.plist
```

- 최소 iOS 17. iOS 26 미만은 Liquid Glass 대신 폴백 디자인.
- 번역은 파일 상단 `L10n(ko:en:)` → `L.t(settings.locale)("키")`.
- 앱은 모듈이 하나라 `private` 타입도 같은 이름의 `internal` 타입과 부딪힌다 — 새 internal 타입 이름엔 기능 접두어를 붙인다.
- `AugmentCore/Migration/AsyncStorageImport.swift`는 RN 버전 사용자의 데이터를 옮긴다. 아직 업데이트하지 않은 사용자를 위해 남겨 둔다.

## Android 아키텍처 (`native/android`)

모듈 하나(`:app`). `applicationId = com.porcana`(영구 고정 — 바꾸면 새 앱), 코드 패키지 `namespace = com.augmentlab`. 구조는 iOS와 같은 경계다.

```
native/android/app/src/main/java/com/augmentlab/
├── core/      # UI 없는 순수 로직(iOS AugmentCore 대응) — 데이터 모델·칼바람/커스텀 규칙·저장소·백업. JVM 테스트는 src/test/
├── app/       # 셸(탭·라우터)·부팅·드래프트 표시·porcana 잔여 정리(cleanup/)
├── feature/   # 화면 단위 (iOS Features/ 대응)
├── ui/        # 공용 UI·디자인 토큰(ui/design — Palette·Spacing·Radius 등, 리터럴 대신 이것만)
└── infra/     # 이미지(Coil)·분석(PostHog·Sentry)·설정(SharedPreferences) 연결
```

- 디자인은 iOS 26 미만 폴백 디자인을 기준으로 삼는다.
- 앱에 넣는 이미지는 `res/drawable-nodpi/`(리소스 이름 규칙 때문에 `<폴더>_<파일>` 밑줄, 예: `augments_bees.png`).
- 번역은 파일 상단 `L10n(ko = mapOf(…), en = mapOf(…))` → 컴포저블 안 `L.t()("키")`.
- 의존성 목록은 `gradle/libs.versions.toml`.

## 웹 아키텍처 (`web/`)

TanStack Start(React 19 + Vite) 정적 프리렌더, Cloudflare Pages 배포. 작업 체계·웹 적응·라우트·스텁 계약은 `docs/migration/web/README.md`.

```
web/src/
├── routes/    # 파일 라우트 — {-$locale}(/ = ko, /en) 아래. W-00 이후 고정
├── core/      # UI 없는 순수 로직(AugmentCore 대응) + *.test.ts
├── app/       # 셸(탭바·상단 바·드래프트 레이아웃)·화면 이동(nav.tsx: useAppNav·AppLink)
├── features/  # 화면 단위. 피처끼리 import 금지(예외: tierlist/top-tier)
├── ui/        # 공용 UI
├── design/    # tokens.css(앱 토큰 1:1)·타이포·Icon. 색·숫자 리터럴 대신 CSS 변수만
├── infra/     # kv(localStorage 안전 래퍼)·설정·저장·이미지
└── seo/       # head·JSON-LD·프리렌더 경로
```

- 공개 페이지(랜딩·홈·티어리스트·증강 도감)는 프리렌더·색인, 앱 화면(드래프트·빌드·마이페이지)은 `ssr:false`·noindex.
- 데이터는 렌더 전에 `loadGameData(locale)`를 await(로케일 레이아웃·클라이언트 엔트리)하고, 렌더 중엔 `gameData(locale)`로 동기로 읽는다.
- 저장 키·`.alab` 형식은 앱과 바이트 단위로 같다.
- 디자인은 iOS 26 근사(Android와 같은 유리 값)를 `backdrop-filter`로 낸다. 시안: Design 아티팩트 "증강연구소 웹 디자인".

## 서버 아키텍처 (`server/`)

NestJS 11 + Prisma 7 + PostgreSQL 17. Oracle Cloud 무료 VM에서 docker compose(Caddy·API·Postgres), 주소는 DuckDNS 무료 서브도메인. 쉬운 설명서(구조·ERD·배포·CI/CD): `docs/server/`. 작업 체계: `docs/migration/server/README.md`.

```
server/src/
├── session/   # 세션 토큰·인증 가드(S-01)
├── account/   # 계정 연결 규칙·/me·탈퇴
├── email/     # 이메일 6자리 코드 로그인
├── oauth/     # google/(서버 경유 PKCE), apple/(iOS)
├── sync/      # POST /v1/sync — 빌드 동기화
└── health/    # GET /healthz
deploy/        # compose.prod.yml·Caddyfile·배포·백업 스크립트·런북
.github/workflows/  # ci-*(PR 테스트), deploy-*(main → 배포), data-sync(패치 일정 크론)
```

- 서버가 하는 일은 **사람마다 다른 데이터**(계정·빌드)뿐이다. 게임 데이터·이미지는 CDN(웹 배포 `/data/v1/`, DDragon·CDragon)이 준다.
- 계약(엔드포인트·오류 형식·동기화 규칙)은 `docs/migration/spec/`이 정답지다. 세 클라이언트가 같은 `sync-cases.json`으로 테스트한다.
- 비밀값은 `server/.env`·VM의 `deploy/.env`에만(git 무시). 로그에 이메일·코드·토큰을 찍지 않는다(공개 저장소).
- 앱에서 이메일·로그인 코드가 보이는 뷰엔 `analyticsPrivate()`(iOS View·Android Modifier)를 붙인다 — 세션 리플레이에서 가리고 그동안 Sentry 화면 캡처를 끈다(개인정보처리방침 약속).
- 개인정보 항목·보관 기간을 바꾸면 개인정보처리방침(`gh-pages` 브랜치 `privacy/`)도 같이 고친다.
