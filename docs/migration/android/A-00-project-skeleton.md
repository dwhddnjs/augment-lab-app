---
id: A-00
title: 프로젝트 골격 + Android 작업 파일
wave: W0
status: todo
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
- [ ] Android 작업 파일 `docs/migration/android/A-xx-*.md` 생성 (iOS 작업 파일을 경로 매핑하고 iOS 교훈을 붙인다)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `make -C native/android test` 통과
- [ ] `bash docs/migration/status.sh` 에 A-xx가 보인다
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] Android Studio로 `native/android`가 열리고 에뮬레이터에 빈 앱이 뜬다
- [ ] 한국어 기기에서 앱 이름이 `증강 연구소`로 보인다
- [ ] 실행 직후 런치 화면이 #0E0F12 (+ API 31 이상이면 로고)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
