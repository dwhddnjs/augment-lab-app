---
id: A-03
title: 설정 저장소·번역 헬퍼
wave: W0
status: todo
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
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] `KeyValueStore` 프로토콜(get/set/remove) — UserDefaults 구현 + 테스트용 메모리 구현(실패 주입 가능)
- [ ] `ThemePreference`(system/light/dark, 그 외 값은 system으로)
- [ ] `LocaleStore`: 저장값 → 없으면 기기 언어(ko면 ko, 아니면 en). 읽기 오류면 현재 값 유지.
- [ ] `@Observable AppSettings`(theme, locale)
- [ ] 번역 헬퍼 `L10n(ko:en:)` + `t(key)`(없으면 en → '') — 파일별 사전 패턴
- [ ] 앱 측(`Infra/Settings/`): 창 `overrideUserInterfaceStyle` 적용, 환경 주입
- [ ] 테스트: 기본값, 보정, 기기 언어 기본값, 저장 왕복

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `make -C native/android test` 통과
- [ ] `bash docs/migration/status.sh diff A-03` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 마이페이지가 생긴 뒤(I-32) 테마를 바꾸면 즉시 반영된다 — I-32에서 함께 확인

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-03-settings-l10n.md`
- iOS 승격 후보:
  - `AppLocale`: I-02a가 `Data/AppLocale.swift`로 소유한다. I-03은 I-02a에 의존하지 않아 같은 정의를 `Settings/AppLocale.swift`에 임시로 뒀다. **I-02a와 I-03이 둘 다 dev에 들어가면 같은 모듈에 중복 정의라 빌드가 깨진다** → 나중에 머지되는 쪽에서 `Settings/AppLocale.swift`를 지운다(정의가 같아 다른 수정은 없음).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
