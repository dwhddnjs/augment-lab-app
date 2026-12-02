---
id: A-43
title: Android 출시 준비
wave: W3
status: todo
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
- [ ] 업로드 키 서명: `keystore.properties`(커밋 금지) → `make -C native/android release` → `jarsigner -verify`로 서명 확인
- [ ] R8: release로 전 화면을 한 번씩 돌려 직렬화·리플렉션 누락이 없는지(필요한 keep 규칙만 `proguard-rules.pro`에)
- [ ] Sentry: `autoUploadProguardMapping` 켜기(토큰 없으면 경고만), 매핑 업로드 확인
- [ ] Data safety 초안(PostHog 사용 분석·Sentry 크래시, 계정 없음, 데이터 판매 없음) — `porcana-to-augmentlab.md` §4-1 표 그대로
- [ ] Play '새로운 기능' 문구 초안(ko·en) — iOS `native/ios/RELEASE.md` 문구와 맞춘다
- [ ] `native/android/RELEASE.md`: 서명·빌드·업로드·매핑 절차

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 내부 테스트 트랙 빌드가 기기에서 실행된다
- [ ] Sentry에 테스트 오류가 난독화 풀린 스택으로 찍힌다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-43-ios-release.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
