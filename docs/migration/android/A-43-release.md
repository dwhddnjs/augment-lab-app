---
id: A-43
title: Android 출시 준비
wave: W3
status: done
depends: A-41, A-42
owns: (직렬 — 이 작업 중에는 다른 Android 작업을 돌리지 않는다)
spec: docs/migration/porcana-to-augmentlab.md §0·§2, app-shell.md §7, android-mapping.md
rn: porcana-app/eas.json, native/ios/RELEASE.md
ios: docs/migration/ios/I-43-ios-release.md
---

# A-43 Android 출시 준비

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
Play Console에 업로드할 수 있는 서명된 AAB를 만든다.

## 체크리스트
- [x] versionCode = porcana 현재 값 + 1 이상(`porcana-to-augmentlab.md` §0에서 확인한 값), versionName 2.0.0
- [x] 업로드 키 서명: `keystore.properties`(커밋 금지) → `make -C native/android release` → `jarsigner -verify`로 서명 확인
- [ ] R8: release로 전 화면을 한 번씩 돌려 직렬화·리플렉션 누락이 없는지(필요한 keep 규칙만 `proguard-rules.pro`에)
    - 정적 확인만 함: 리플렉션 사용처 없음, `@Serializable` 21개의 `$$serializer`가 `mapping.txt`에 모두 남음, type-safe 내비게이션 안 씀 → keep 규칙 추가 없음. **실행 확인은 사용자 확인 1줄(RELEASE.md 4번 화면 목록)**
- [x] Sentry: `autoUploadProguardMapping` 켜기(토큰 없으면 경고만), 매핑 업로드 확인 — 토큰 있을 때만 켜짐, 토큰 없이 빌드 통과·경고 확인. 실제 업로드는 토큰이 없어 못 봄(사용자 확인 2줄)
- [x] Data safety 초안(PostHog 사용 분석·Sentry 크래시, 계정 없음, 데이터 판매 없음) — `porcana-to-augmentlab.md` §4-1 표 그대로
- [x] Play '새로운 기능' 문구 초안(ko·en) — iOS `native/ios/RELEASE.md` 문구와 맞춘다
- [x] `native/android/RELEASE.md`: 서명·빌드·업로드·매핑 절차

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 내부 테스트 트랙 빌드가 기기에서 실행된다
- [ ] Sentry에 테스트 오류가 난독화 풀린 스택으로 찍힌다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-43-ios-release.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-03 · 완료 (6a)
- 한 일
  - versionCode 17: Play Console 프로덕션 트랙 활성·최신 16(1.3.0), EAS 원격 카운터도 16.
  - 업로드 키: EAS production 키 = 로컬 jks(지문 대조), 비밀번호 `keytool`로 검증. `keystore.properties`(600, gitignore)를 메인 체크아웃 `native/android/`와 `~/Desktop/google keys/porcana/`에 둠. `make release` → `jarsigner -verify` "jar verified", 서명 인증서 SHA1 E8:BF:B1:81… 확인.
  - Sentry: org·project 지정, `SENTRY_AUTH_TOKEN` 있을 때만 R8 매핑 자동 업로드. 없으면 release 때 경고 한 줄. ProguardUuid는 늘 AAB에 박힘 → RELEASE.md 6번으로 나중에 올릴 수 있음.
  - `native/android/RELEASE.md`: 키·versionCode·빌드·업로드·확인·매핑·데이터 보안 표·'새로운 기능'(ko·en).
- 주의점
  - '새로운 기능'은 iOS 문구와 다르게 **서비스 전환 공지**로 시작한다(porcana 사용자에겐 다른 앱이 됨, 데이터는 이어지지 않고 지움).
  - 데이터 보안 표에 `porcana-to-augmentlab.md` §4-1에 없던 "기기 또는 기타 ID(PostHog 익명 ID)"를 더했다 — Play 기준으로 앱이 만든 식별자도 여기에 해당.
  - Play Console 홈 공지: **2027년 2월까지 판매자 상태 선언** 필요(안 하면 앱 삭제) — 사용자.
- 사용자가 볼 것: RELEASE.md 4번 2줄(내부 테스트 실행·전 화면 R8 확인, Sentry 매핑). 그 전에 §4-1·§4-2 Play Console 항목.
