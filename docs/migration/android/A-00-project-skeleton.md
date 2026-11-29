---
id: A-00
title: 프로젝트 골격 + Android 작업 파일
wave: W0
status: done
depends: I-44
owns: native/android/, docs/migration/android/, docs/migration/spec/android-mapping.md
stubs: native/android/app/src/main/java/com/augmentlab/app/shell/MainActivity.kt (→ A-06a)
spec: docs/migration/spec/design-system.md §5·§6, app-shell.md §5, android/README.md
rn: app.json, assets/, node_modules/@expo/vector-icons/build/vendor/react-native-vector-icons/
ios: docs/migration/ios/I-00-project-skeleton.md
---

# A-00 프로젝트 골격 + Android 작업 파일

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
모든 Android 작업의 바탕을 만든다. 이 작업이 dev에 머지되기 전에는 다른 Android 작업을 시작하지 않는다.

## 체크리스트
- [x] Gradle 프로젝트 `native/android` (모듈 `:app` 하나, 버전 카탈로그 `gradle/libs.versions.toml`, wrapper 9.9.3)
    - `namespace = "com.augmentlab"`, `applicationId = "com.porcana"`(영구), versionName 2.0.0, minSdk 26, targetSdk 36
    - compileSdk 37.2 — Compose BOM 2026.11.01이 37.1 이상을 요구한다(README의 36에서 바뀜. targetSdk는 그대로 36)
    - 의존성(이후 추가 금지): Compose BOM + Material3, Navigation Compose, kotlinx.serialization, Coil 3(+okhttp), PostHog, Sentry(+Gradle 플러그인, 업로드는 꺼 둠), Play In-App Review, JUnit4
- [x] 표시 이름 `Augment Lab` / ko `증강 연구소`, URL scheme `augmentlab`, 적응형 아이콘(배경 #0E0F12 + `adaptive-foreground.png`), 런치(26~30 단색, 31+ 시스템 스플래시 + 로고)
- [x] 에셋 → `res/drawable-nodpi/<폴더>_<파일>`(소문자·밑줄). 예: `R.drawable.augment_card_frame_gold`, `R.drawable.headliners_kda_mark`, 로고 `R.drawable.brand_logo`
- [x] 아이콘 폰트 `res/font/material_community_icons.ttf`·`material_icons.ttf`, glyphmap `assets/glyphmaps/*.json`
- [x] 데이터 JSON: 빌드 태스크 `copyDataJson`이 `src/features/*/data/*.json` + `src/lib/version.json`을 `assets/data/`로 넣는다(15개 확인)
- [x] 서명 틀: `keystore.properties`(gitignore, 예시 `keystore.properties.example`) 있으면 release에 업로드 키 서명
- [x] `native/android/Makefile` — `build`(assembleDebug) · `test`(testDebugUnitTest) · `release`(bundleRelease) · `clean`
- [x] 진입점 스텁 `app/shell/MainActivity.kt`: edge-to-edge + "Augment Lab" 텍스트 (A-06a가 넘겨받는다)
- [x] `docs/migration/spec/android-mapping.md` — 패키지 경로, 아이콘, glass 폴백, 시트, 뒤로가기, edge-to-edge, 회전, 백업, 햅틱
- [x] Android 작업 파일 `docs/migration/android/A-xx-*.md` 생성 (iOS 작업 파일을 경로 매핑하고 iOS 교훈을 붙인다)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh` 에 A-xx가 보인다
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] Android Studio로 `native/android`가 열리고 에뮬레이터에 빈 앱이 뜬다
- [ ] 한국어 기기에서 앱 이름이 `증강 연구소`로 보인다
- [ ] 실행 직후 런치 화면이 #0E0F12 (+ API 31 이상이면 로고)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · A-00 완료
- **한 일**
  - Gradle 9.9.3 wrapper, AGP 9.5.3(내장 Kotlin) + Kotlin 2.4.21 Compose·serialization 플러그인, Sentry Gradle 6.28.0(업로드 꺼 둠). 라이브러리: Compose BOM 2026.11.01, activity 1.13.0, lifecycle 2.11.1, navigation 2.10.2, serialization 1.13.0, Coil 3.6.3, PostHog 4.1.0, Sentry 8.66.0, review-ktx 2.0.2.
  - compileSdk 37.2: 최신 Compose가 37.1 이상을 요구한다. 로컬 SDK에 `platforms;android-37.2`를 설치했다. targetSdk는 36 그대로.
  - 데이터 JSON: `copyDataJson` 태스크가 assets에 넣는다. `src/lib`에 TS가 섞여 있어 srcDirs는 못 쓴다.
  - 이미지 42개 + `brand_logo` + `ic_launcher_foreground`, 폰트 2개, glyphmap 2개.
  - 작업 파일: iOS 파일에서 스크립트로 43개를 만들고 A-45·A-46은 손으로 썼다. 빠진 것: I-00(이 작업), I-04c(이관 없음 → A-45), I-41-0x(해당 A 작업의 "iOS 교훈"에 넣음). A-42·A-43·A-44 체크리스트는 Android에 맞게 다시 썼다. iOS 승격 후보에 따라 A-14에 A-11, A-22에 A-06a 의존을 더했다.
- **확인**: `make -C native/android build`·`test` 통과. `assembleRelease`(R8, 서명 없음)도 통과. APK 확인: `com.porcana` 2.0.0 (1), target 36, ko 라벨 `증강 연구소`, `assets/data/` 15개.
- **주의점**
  - versionCode는 아직 1이다. porcana 현재 값을 못 읽었다(`porcana-app`에 node_modules가 없다). A-43에서 §0 값 + 1로 바꾼다.
  - 생성된 작업 파일의 체크리스트는 iOS 문장 그대로다. 각 작업을 시작할 때 Compose 기준으로 고쳐 쓴다.
- **사용자가 볼 것**: Android Studio로 `native/android`를 열어 에뮬레이터 실행(위 사용자 확인 3줄).
