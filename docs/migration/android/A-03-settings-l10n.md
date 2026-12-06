---
id: A-03
title: 설정 저장소·번역 헬퍼
wave: W0
status: done
depends: A-00
owns: native/android/app/src/main/java/com/augmentlab/core/settings/, native/android/app/src/test/java/com/augmentlab/core/settings/, native/android/app/src/main/java/com/augmentlab/infra/settings/
spec: storage.md §1·§5, android-mapping.md
rn: src/hooks/use-locale.ts, src/hooks/use-theme-preference.ts, src/hooks/use-theme.ts, src/lib/i18n.ts
ios: docs/migration/ios/I-03-settings-l10n.md
---

# A-03 설정 저장소·번역 헬퍼

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
테마·언어 설정과 번역 패턴을 만든다. 키-값 저장소도 여기서 정한다(빌드 저장소가 이어서 쓴다).

## 체크리스트
> iOS 체크리스트를 Compose 용어로 고쳐 썼다.
- [x] `KeyValueStore` 인터페이스(get/set/remove, 실패는 예외) — `SharedPreferencesStore`(infra) + 테스트용 `MemoryKeyValueStore`(실패 주입 가능)
- [x] `ThemePreference`(system/light/dark, 그 외 값은 system으로)
- [x] `LocaleStore`: 저장값 → 없으면 기기 언어(ko면 ko, 아니면 en). 읽기 오류면 현재 값 유지.
- [x] `AppSettings`(theme, locale) — Compose 스냅샷 상태(`mutableStateOf`)
- [x] 번역 헬퍼 `L10n(ko, en)` + `t(key)`(없으면 en → '') — 파일별 사전 패턴
- [x] 앱 측(`infra/settings/`): `ProvideAppSettings` — 테마를 팔레트·상태바 아이콘에 강제, `LocalAppSettings` 주입
- [x] 테스트: 기본값, 보정, 기기 언어 기본값, 저장 왕복

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-03` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 마이페이지가 생긴 뒤(A-32) 테마를 바꾸면 즉시 반영된다 — A-32에서 함께 확인

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-03-settings-l10n.md`
- iOS 승격 후보:
  - `AppLocale`: I-02a가 `Data/AppLocale.swift`로 소유한다. I-03은 I-02a에 의존하지 않아 같은 정의를 `Settings/AppLocale.swift`에 임시로 뒀다. **I-02a와 I-03이 둘 다 dev에 들어가면 같은 모듈에 중복 정의라 빌드가 깨진다** → 나중에 머지되는 쪽에서 `Settings/AppLocale.swift`를 지운다(정의가 같아 다른 수정은 없음).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · A-03 완료
- **한 일**
  - `core/settings/`: `KeyValueStore` · `MemoryKeyValueStore`(`failReads`·`failWrites`, main에 둬서 다른 작업 테스트·프리뷰도 쓴다) · `ThemePreference.fromStored` · `LocaleStore`(`locale:v1`, 기기 언어는 `Locale.forLanguageTag(첫 선호 언어).language` — `kok`은 en) · `AppSettings` · `L10n`
  - `infra/settings/AppSettingsProvider.kt`: `SharedPreferencesStore`(파일 `augmentlab`, 키는 RN·iOS와 같다) · `LocalAppSettings` · `ProvideAppSettings` · `L10n.t()`
- **iOS와 다른 점**
  - 바꾸기는 `setTheme()` 대신 프로퍼티 대입: `settings.theme = ThemePreference.dark`, `settings.locale = AppLocale.ko`(즉시 반영 + 저장, 쓰기 실패 무시). Kotlin에서 `setTheme` 함수는 프로퍼티 setter와 JVM 이름이 부딪힌다.
  - `AppLocale`은 `core.data`(A-02a)에 이미 있어 그대로 쓴다 — iOS 같은 중복 정의 문제 없음.
  - 테마 강제: iOS `overrideUserInterfaceStyle` 대신 `ProvideAppSettings`가 `dark`를 정해 `ProvidePalette(dark)`(A-01)에 넘기고 상태바·내비게이션바 아이콘 색을 맞춘다. Material3 `MaterialTheme` colorScheme은 건드리지 않았다 — Material 컴포넌트(AlertDialog·Switch 등)를 쓰는 작업이 생기면 A-06a 루트에서 `dark`로 함께 맞춘다.
- **확인**: `make build` 통과, `make test` 통과(`SettingsTest` 9개)
- **주의점**
  - `SharedPreferencesStore`는 JVM 테스트가 없다(Robolectric 미도입). 얇은 래퍼라 A-06a 이후 실기기에서 저장 왕복을 본다.
  - `apply()`는 비동기 쓰기라 쓰기 실패를 알 수 없다 — RN·iOS도 쓰기 실패를 무시하므로 같다.
  - `status.sh diff`는 로컬 `dev` 기준이다. 로컬 dev가 뒤처져 있으면 머지된 다른 작업 파일까지 잡힌다 → `git diff --name-only origin/dev...HEAD`로 확인했다(owns 안 5개 파일뿐).
- **다음 작업이 알아야 할 것**
  - A-06a: `val settings = remember { AppSettings(SharedPreferencesStore(context)) }` → `ProvideAppSettings(settings) { … }`. 언어 변경을 `GameData`(A-02a)에 넘기는 연결도 A-06a에서.
  - A-33(데이터 초기화·백업 복원) 뒤에는 `settings.reload()`.
  - A-04a: 작은 값은 `KeyValueStore`로, 테스트는 `MemoryKeyValueStore`로.
  - 화면: `val settings = LocalAppSettings.current`, 번역은 `val t = L.t()`.
- **사용자가 볼 것**: 지금은 화면이 없다. A-32(마이페이지)에서 테마 즉시 반영을 확인.
