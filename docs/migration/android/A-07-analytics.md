---
id: A-07
title: 분석·크래시
wave: W0
status: done
depends: A-00
owns: native/android/app/src/main/java/com/augmentlab/infra/analytics/
spec: app-shell.md §7, android-mapping.md
rn: src/lib/analytics.ts, src/app/_layout.tsx
ios: docs/migration/ios/I-07-analytics.md
---

# A-07 분석·크래시

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
PostHog·Sentry를 RN과 같은 설정·같은 화면 이름으로 연결한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] PostHog: key·host, DEBUG에서 끔, 세션 리플레이(마스킹 끔), 생명주기 자동 수집
- [x] Sentry: dsn, DEBUG에서 끔, 스크린샷 첨부
- [x] `Analytics.trackScreen(name)`: `$screen` + Sentry 태그·breadcrumb + 이전 화면 `screen_left {screen, duration_s}`
- [x] `Analytics.appDidEnterBackground()` / `appDidBecomeActive()`: 백그라운드 시간 제외, active에서 타이머 재시작

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-07` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] (선택) Release 빌드 실행 후 PostHog에 `$screen`이 RN과 같은 이름으로 찍힌다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-07-analytics.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- ✅ 반영됨(2026-11-30, `native/promote-manifest`) — **`AndroidManifest.xml`에 Sentry 자동 초기화 끄기 (중요 — 시작 시 크래시 가능)**
  - `sentry-android`가 `SentryInitProvider`를 manifest에 넣어 앱 시작 때 자동으로 초기화한다. manifest에 `io.sentry.dsn`이 없으면 DSN이 null인 채 `Sentry.init`이 `IllegalArgumentException("DSN is required…")`을 던지고, `SentryAndroid.init`은 이 예외를 잡지 않는다(8.66.0 바이트코드로 확인, 실기기 실행은 안 함). 디버그·릴리스 모두 해당된다.
  - 고칠 것: `<application>` 안에 `<meta-data android:name="io.sentry.auto-init" android:value="false" />` 한 줄. 그러면 `Analytics.start()`의 수동 초기화만 남는다.
  - manifest는 소유 작업이 없다(A-00 완료). 짧은 직렬 작업으로 반영하거나 A-06a에 맡긴다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · A-07 완료
- **한 일**: `infra/analytics/Analytics.kt` 하나. `object Analytics` — `start(context)`·`trackScreen(name)`·`appDidEnterBackground()`·`appDidBecomeActive()`. 메인 스레드 전용.
  - PostHog Android 4.1.0: 세션 리플레이 켬(텍스트 입력·이미지 마스킹 끔), 생명주기 수집 켬, `captureScreenViews = false`(Activity 이름이 섞이지 않게), 터치 자동 수집(`captureElementInteractions`·rage·dead click) 끔.
  - Sentry 8.66: dsn, `isAttachScreenshot`. 화면마다 태그 `screen`과 breadcrumb `navigation`.
  - `screen_left {screen, duration_s}`: 화면이 바뀔 때·백그라운드로 갈 때. `duration_s`는 초 반올림, 시간은 `System.nanoTime`(시계 변경에 안 흔들림). active가 되면 타이머 재시작.
  - 디버그 판정: `BuildConfig`가 꺼져 있어(빌드 설정은 owns 밖) `ApplicationInfo.FLAG_DEBUGGABLE`을 런타임에 본다. 디버그면 SDK를 만들지 않고 모든 함수가 아무것도 안 한다.
- **확인**: `make build`·`make test` 통과. 릴리스 경로도 런타임 분기라 디버그 빌드에서 같이 타입 검사된다.
- **주의점**: Sentry 자동 초기화 → 승격 후보 참고(시작 시 크래시 가능, manifest 한 줄).
- **다음 작업이 알아야 할 것 (A-06a)**
  - `MainActivity.onCreate`에서 `Analytics.start(applicationContext)`.
  - `onStop` → `Analytics.appDidEnterBackground()`, `onStart` → `appDidBecomeActive()`(Activity가 하나라 프로세스 생명주기와 같다).
  - 화면이 바뀔 때 `Analytics.trackScreen("<RN 라우트 문자열>")` — 목록은 app-shell §7.
- **사용자가 볼 것**: 디버그에선 꺼져 있어 에뮬레이터 디버그 빌드로는 볼 게 없다. 릴리스 빌드에서 PostHog `$screen`·`screen_left`와 Sentry 태그가 RN 때와 같은 이름으로 들어오는지 확인한다.
