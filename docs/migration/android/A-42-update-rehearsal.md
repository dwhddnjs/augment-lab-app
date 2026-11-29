---
id: A-42
title: 업데이트 설치 리허설 (porcana 위에 덮어 설치)
wave: W3
status: todo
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
- [ ] porcana 최신 프로덕션 APK/AAB(같은 `com.porcana`)를 에뮬레이터에 설치 → 로그인·데이터를 남겨 둔다
- [ ] 같은 업로드 키로 서명한 증강연구소 release를 `adb install -r`로 덮어 설치(versionCode가 더 커야 한다)
- [ ] 첫 실행: 크래시 없음, A-45 정리 후 RN 잔여 파일(`RKStorage`·Expo 파일·토큰)이 없다(`adb shell run-as com.porcana ls`)
- [ ] 두 번째 실행부터 정리를 다시 하지 않는다
- [ ] 결과 기록

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 덮어 설치 후 앱이 증강연구소로 뜬다(이름·아이콘)
- [ ] 빌드 저장·백업 내보내기/가져오기가 정상

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-42-migration-rehearsal.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
