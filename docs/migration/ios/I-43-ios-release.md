---
id: I-43
title: iOS 출시 준비
wave: W3
status: done
depends: I-41, I-42
owns: (직렬 — 이 작업 중에는 다른 iOS 작업을 돌리지 않는다)
spec: app-shell.md §7
rn: app.json(privacyManifests), eas.json
---

# I-43 iOS 출시 준비

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
TestFlight에 올릴 수 있는 상태로 만든다.

## 체크리스트
- [x] PrivacyInfo.xcprivacy = app.json `privacyManifests`와 동일
- [x] 버전 2.0.0, 빌드 번호 > EAS 원격 값(`eas build:version:get -p ios`)
- [x] 서명(Xcode 자동, 팀 W6FUWFHBPW = RN 앱 팀)
- [x] Sentry dSYM 업로드 빌드 단계
- [x] 아카이브 → TestFlight 업로드 절차 문서화
- [x] App Store '새로운 기능' 문구 초안(ko·en)

## 완료 기준
- [x] 체크리스트 전부 완료, 사용자 확인 결과 기록
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 시뮬레이터에서 보고 체크)
- [x] TestFlight 빌드가 기기에서 실행된다
- [ ] Sentry에 테스트 오류가 심볼과 함께 찍힌다 — 확인 기록 없음(아래 2026-12-06)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-27 · wip (fd) — 의존(I-41·I-42) 전에 시뮬레이터 없이 되는 줄만 미리
- 마친 줄:
  - `AugmentLab/PrivacyInfo.xcprivacy` — app.json `privacyManifests`와 plist 비교로 같음 확인, 번들에 들어감.
  - 빌드 번호 25(`eas build:version:get -p ios` = 24), 버전 2.0.0.
  - 빌드 단계 "Upload dSYM to Sentry"(`Scripts/upload-dsym.sh`): Release에서만, 토큰 없으면 경고만. Release 시뮬레이터 빌드로 통과 확인.
  - `native/ios/RELEASE.md` — 서명·토큰·빌드 번호(EAS 원격도 맞추기)·아카이브·업로드·TestFlight·dSYM 확인, '새로운 기능' 초안 ko·en.
- 남은 것: 서명 팀 선택(사용자), I-41·I-42 끝난 뒤 '새로운 기능' 2·3번째 줄 확정, 사용자 확인 2줄(TestFlight 실행·Sentry 심볼) → done/PR.
- 주의점: 이 브랜치는 dev 위다. pbxproj를 건드렸으니(빌드 번호 2곳 + 빌드 단계 1개) 다른 작업이 pbxproj를 바꾸면 이걸 다시 쌓는다. 아카이브로 EAS 밖에서 올리면 `eas build:version:set -p ios`로 원격 번호를 맞춰야 RN 핫픽스 빌드가 안 겹친다.

### 2026-11-27 · dev 반영 (5d) — 사용자 단계만 남김
- fd의 준비분(PrivacyInfo·빌드 번호 25·dSYM 단계·RELEASE.md)에 dev를 합쳤다(충돌 없음). 빌드 통과 후 dev에 넣었다. 이제 사용자는 dev에서 바로 Xcode로 아카이브하면 된다.
- '새로운 기능' 확인 결과를 RELEASE.md에 적었다. 3번째 줄은 확정이고, 2번째 줄은 사용자가 정한다.
- **남은 것(사용자)**
  1. Xcode 서명 팀 선택
  2. 아카이브 → TestFlight(RELEASE.md 절차)
  3. TestFlight 빌드가 기기에서 실행되는지 확인
  4. Sentry 테스트 오류에 심볼이 붙는지 확인
  5. `eas build:version:set -p ios`로 원격 빌드 번호를 25로 맞추기
- 끝나면 이 파일의 체크 3줄을 채우고 `status: done`으로 바꾼다.

### 2026-11-27 · 서명 팀 (5d)
- 팀을 RN 앱과 같은 `W6FUWFHBPW`로 정해 pbxproj(Debug·Release)에 넣었다. RN `ios/` 프로젝트의 `DEVELOPMENT_TEAM`과 같은 값이다.
- 확인: 업로드 없이 Release 아카이브를 해 봤다(`generic/platform=iOS`, Sentry 업로드 끔). ARCHIVE SUCCEEDED. 서명은 Apple Development, TeamIdentifier W6FUWFHBPW, 번들 ID com.augmentlab, 2.0.0 (25), dSYM 포함.
- **남은 것(사용자 승인 필요 — 외부로 나가는 단계)**: 배포 인증서 생성과 TestFlight 업로드, 기기 실행, Sentry 심볼 확인, `eas build:version:set -p ios`로 25 맞추기. 이 Mac에는 배포 인증서와 `SENTRY_AUTH_TOKEN`이 없다.

### 2026-11-27 · TestFlight 업로드 (5d, 사용자 승인 후)
- 아카이브: `~/Library/Developer/Xcode/Archives/2026-11-27/AugmentLab-2.0.0-25.xcarchive`(dev ed16ba1, 2.0.0 (25)). dSYM UUID `72B8EC3A-4097-3179-9189-1F65C294314B`.
- `xcodebuild -exportArchive`(app-store-connect, upload, `-allowProvisioningUpdates`) → **Upload succeeded / EXPORT SUCCEEDED**.
  - 경고 1: iOS 26.5 SDK로 빌드됨. 2027년 4월부터는 iOS 27 SDK(Xcode 27)가 필요하다.
  - 경고 2: Apple 심볼 업로드에서 Sentry.framework dSYM이 빠졌다. 바이너리로 들어온 SDK라서 생긴 것이고, 우리 앱 dSYM이나 Sentry 쪽 심볼과는 관계없다.
- EAS 원격 iOS 빌드 번호를 24에서 25로 맞췄다(`eas build:version:get -p ios` = 25).
- 아카이브 때 `SENTRY_AUTH_TOKEN`이 없어 dSYM 업로드를 건너뛰었다. RELEASE.md 6번 명령으로 사용자가 올린다.
- **남은 것(사용자)**: TestFlight 처리가 끝나면 기기에 설치해 실행 확인, Sentry dSYM 업로드와 심볼 확인. 끝나면 "I-43 마무리"라고 하면 된다.

### 2026-11-30 · 빌드 26 준비
- 빌드 25(11-27, dev ed16ba1) 뒤의 수정(드래프트 회전·헤더 블러·드래프트 닫기 검은 화면·탭바 사라짐·탭바 깜빡임)을 담으려고 빌드 번호를 26으로 올렸다. 버전은 2.0.0 그대로.
- **남은 것(사용자 승인 필요)**: dev 머지 → 아카이브 → TestFlight 업로드 → `eas build:version:set -p ios`로 원격 26 → 기기에서 저장·나가기·스와이프 뒤로가기 확인 → 심사 제출.

### 2026-12-06 · 완료 처리
- iOS 네이티브 앱을 출시했다(사용자 보고). 2.0.0 → 2.0.1(27, PR #162) → 2.0.2(28) 심사 제출(PR #206).
- **Sentry 심볼 확인은 기록이 없다.** 이 Mac에 `SENTRY_AUTH_TOKEN`이 없어서 dSYM 자동 업로드(`Scripts/upload-dsym.sh`)는 건너뛰었다. 크래시가 심볼 없이 찍히면 `native/ios/RELEASE.md`의 수동 업로드 절차로 올린다.
- RN 제거(R-01) 뒤라 EAS 원격 빌드 번호를 맞추는 단계는 더 필요 없다.
