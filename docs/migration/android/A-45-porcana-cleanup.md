---
id: A-45
title: porcana 잔여 데이터 정리
wave: W3
status: todo
depends: A-04a, A-06c
owns: native/android/app/src/main/java/com/augmentlab/app/cleanup/, native/android/app/src/test/java/com/augmentlab/app/cleanup/
spec: docs/migration/porcana-to-augmentlab.md §3, storage.md, android-mapping.md
rn: ~/Desktop/porcana-app/package.json (AsyncStorage·MMKV·Supabase·expo-updates·expo-image)
ios: -
---

# A-45 porcana 잔여 데이터 정리

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
porcana(같은 `com.porcana`) 위에 업데이트로 깔렸을 때, 첫 실행 1회만 RN porcana가 남긴 데이터를 지운다. **이관이 아니라 삭제다.** 증강연구소 자신의 저장소(`builds:v1`, 설정 SharedPreferences)는 절대 건드리지 않는다.

## 체크리스트
- [ ] porcana 설치본에서 실제로 남는 경로를 먼저 적는다(`adb shell run-as com.porcana find .`) — 추측으로 지우지 않는다
    - 후보: `databases/RKStorage*`(AsyncStorage, Supabase 세션 토큰 포함), `files/mmkv/`, `files/.expo-internal/`·`files/expo-updates/`·`.expo-*`, `cache/`의 expo-image·OkHttp 캐시, `shared_prefs/`의 RN·Expo 항목
- [ ] `PorcanaCleanup.run(context)`: 위 목록만 지운다(허용 목록 방식). 증강연구소가 쓰는 파일·키와 이름이 겹치지 않는지 확인
- [ ] 1회 표시: SharedPreferences `cleanup:porcana:v1 = true`(백업 제외 키). 실패해도 앱은 계속 뜬다(Sentry에만 보고)
- [ ] 부팅에서 호출: A-06c `Boot`의 시작 지점에 한 줄 — Boot 파일은 A-06c 소유라 **승격 후보**로 적고 사용자가 반영
- [ ] JVM 테스트: 임시 폴더에 가짜 porcana 구조 + 증강연구소 파일을 만들고 porcana 쪽만 지워지는지

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `make -C native/android test` 통과
- [ ] `bash docs/migration/status.sh diff A-45` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] porcana 위에 덮어 설치 → 첫 실행 뒤 `run-as`로 잔여 파일이 없다 (A-42에서 함께 본다)

## iOS 교훈 (시작 전에 읽는다)
- iOS는 RN 데이터를 이관했다(I-04c). Android는 앱이 다르므로 이관하지 않는다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
