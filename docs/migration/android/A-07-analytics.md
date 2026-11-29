---
id: A-07
title: 분석·크래시
wave: W0
status: todo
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
- [ ] PostHog: key·host, DEBUG에서 끔, 세션 리플레이(마스킹 끔), 생명주기 자동 수집
- [ ] Sentry: dsn, DEBUG에서 끔, 스크린샷 첨부
- [ ] `Analytics.trackScreen(_ name: String)`: `$screen` + Sentry 태그·breadcrumb + 이전 화면 `screen_left {screen, duration_s}`
- [ ] `Analytics.appDidEnterBackground()` / `appDidBecomeActive()`: 백그라운드 시간 제외, active에서 타이머 재시작

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-07` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] (선택) Release 빌드 실행 후 PostHog에 `$screen`이 RN과 같은 이름으로 찍힌다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-07-analytics.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
