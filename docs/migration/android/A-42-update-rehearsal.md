---
id: A-42
title: 업데이트 설치 리허설 (porcana 위에 덮어 설치)
wave: W3
status: done
depends: A-06c, A-33, A-45
owns: (직렬 — 이 작업 중에는 다른 Android 작업을 돌리지 않는다)
spec: docs/migration/porcana-to-augmentlab.md, storage.md, android-mapping.md
rn: porcana-app(`~/Desktop/porcana-app`) 설치본
ios: docs/migration/ios/I-42-migration-rehearsal.md
---

# A-42 업데이트 설치 리허설 (porcana 위에 덮어 설치)

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
porcana 설치본 위에 증강연구소를 업데이트로 덮어 설치했을 때 앱이 깨끗하게 시작하는지 확인한다. (Android는 RN 데이터를 이관하지 않는다 — A-45가 지운다.)

## 체크리스트
- [x] porcana 최신 프로덕션 APK/AAB(같은 `com.porcana`)를 에뮬레이터에 설치 → 로그인·데이터를 남겨 둔다
- [x] 같은 업로드 키로 서명한 증강연구소 release를 `adb install -r`로 덮어 설치(versionCode가 더 커야 한다)
- [x] 첫 실행: 크래시 없음, A-45 정리 후 RN 잔여 파일(`RKStorage`·Expo 파일·토큰)이 없다(`adb shell run-as com.porcana ls`)
- [x] 두 번째 실행부터 정리를 다시 하지 않는다
- [x] 결과 기록

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 덮어 설치 후 앱이 증강연구소로 뜬다(이름·아이콘)
- [ ] 빌드 저장·백업 내보내기/가져오기가 정상

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-42-migration-rehearsal.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-03 · 완료 (s29d, 에뮬레이터 Pixel 9a API 36 userdebug)
**프로덕션 대신 쓴 것(같은 구조의 리허설)** — porcana 프로덕션 APK가 디스크에 없고 업로드 키 비밀번호는 사용자 자격 증명이라:
- porcana = `~/Desktop/porcana-app`(a2b66b1, 1.3.0, versionCode 1) release를 **소스에서 빌드**(porcana 기본 `android/app/debug.keystore` 서명). porcana 소스는 바꾸지 않았다.
- 증강연구소 = 이 브랜치 release(2.0.0, versionCode 1)를 **같은 porcana debug 키로 apksigner 재서명** → `adb install -r` 덮어 설치 성공(서명 같음, versionCode 같아도 허용).
- 실제 업로드 키·porcana Play versionCode 확인은 A-43(porcana-to-augmentlab.md §0)에 남는다.

**결과**
1. porcana 실행(온보딩 → 시작하기) 후 데이터 179개: `databases/RKStorage(-journal)`·`updates.db(-wal,-shm)`, `files/.expo-internal`, Glide·http 캐시, prefs `dev.expo.EASSharedPreferences` 등.
2. 덮어 설치 + 첫 실행: 크래시 없음(`logcat -b crash` 빈), 홈 정상, 플래그 `cleanup:porcana:v1 = true`.
   - ❌→✅ **허용 목록 밖 잔여 7개 발견**(전부 porcana 실행 시각에 생긴 파일): `cache/updates.db.lck`, `files/dev.expo.modules.core.logging.dev.expo.updates`, `files/okhttp/`, prefs `expo.modules.kotlin.PersistentDataManager`, WebView `app_webview/`(쿠키)·`cache/WebView/`·prefs `WebViewChromiumPrefs` → `PorcanaCleanup` 목록에 추가, 테스트 픽스처 갱신.
   - 다시 처음부터(porcana 새 설치 → 덮어 설치) 돌려 남은 것: `app_textures`·`cache/oat_primary`·`files/profileInstalled`·`profileinstaller_…dat`(시스템·androidx — 증강연구소도 만든다)와 증강연구소 자신의 것뿐.
3. 2회차 실행: 1회차 뒤 심어 둔 `files/mmkv/probe`가 그대로 남음 → 정리를 다시 하지 않는다.
4. 앱 이름: 기본 "Augment Lab", ko "증강 연구소", 아이콘 `BW.xml`(증강연구소 적응형 아이콘).

**주의점**
- 이 Mac에서 Gradle(JDK 17)의 큰 jar 다운로드가 `Tag mismatch!`(TLS)로 깨진다 — curl은 같은 파일을 해시까지 정상으로 받는다. porcana 빌드는 실패한 jar만 curl로 로컬 메이븐에 받아 `--init-script`로 먼저 보게 해 통과했다(스크립트는 세션 scratchpad, 저장소에 넣지 않음). 프록시·VPN을 의심.
- 아직 사용자 확인 2줄(이름·아이콘 눈으로, 빌드 저장·백업)은 사용자 몫.

