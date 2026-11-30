---
id: A-06c
title: 부팅 연출·프리웜 연결
wave: W0
status: done
depends: A-06a, A-05
owns: native/android/app/src/main/java/com/augmentlab/app/boot/
spec: app-shell.md §5·§6, design-system.md §2.11·§3.1·§3.2, android-mapping.md
rn: src/components/navigation/{animated-splash-overlay,setup-screen}.tsx, src/hooks/use-image-prewarm.ts
ios: docs/migration/ios/I-06c-boot.md
---

# A-06c 부팅 연출·프리웜 연결

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
부팅 순서와 첫 화면 연출을 RN과 같게 한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `Boot.start()`: 설정 로드. Android는 AsyncStorage 이관이 없다(storage §4, porcana 정리는 A-45). 프리웜 시작은 `BootOverlay`(GameData가 필요)
- [x] `AnimatedSplashOverlay`: 600ms 키프레임(§3.1), 끝나면 제거
- [x] `SetupScreen`: 첫 실행만, 진행률, 100%가 되면 450ms 페이드. 플래그 확인 중에는 메인 UI를 아래에 그린다.

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-06c` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 첫 설치: 셋업 진행률 → 100% → 페이드 후 홈
- [ ] 두 번째 실행: 셋업 없이 바로 홈
- [ ] 스플래시 페이드가 RN과 같은 느낌이다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-06c-boot.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `RealTime`(배율 무시)·inOut(quad)·σ → Skia 마스크 반경 환산을 `app/boot/Boot.kt`에 private로 또 뒀다(A-25a·A-14·A-11과 같은 것) → `ui/design`(Motion·Shadow)으로 한 번에 올리는 직렬 작업 후보.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `app/boot/Boot.kt` 하나에 전부.
  - `Boot.start(context, settings)`: `settings.reload()`만(이관 없음).
  - `BootOverlay()`: 첫 화면에서 `PrewarmService(context, LocalGameData, SharedPreferencesStore)`(A-05)를 한 번 만들고 `ImagePrewarmEffect`로 시작·포그라운드 보충. `showSetup`이면 `SetupScreen`, 꺼지면 450ms 페이드(inOut quad). 맨 위에 `AnimatedSplashOverlay`.
  - `AnimatedSplashOverlay`: `Brand.splashBg` 판, 600ms. opacity = Reanimated 키프레임 그대로(0–20% 1, 20–70% `1 − elastic(0.7)`, 이후 0), 끝나면 빠진다. 터치를 막는다.
  - `SetupScreen`: 로고 120(`brand_logo` = `assets/store/adaptive-foreground.png`와 같은 파일), 진행 바 240×6(트랙 raised·채움 accent + 빛 σ 5, 트랙 밖으로 안 나감, 폭 애니메이션 없음), 퍼센트 `tnum`, 안내 caption 바닥 64. 터치를 막는다.
- 검증: `make build`·`make test` 통과.
- 주의점
  - 스플래시 키프레임의 scale(화면높이/90 → 1)은 단색 판이라 보이지 않아 뺐다(iOS와 같다).
  - 프리웜 서비스는 로케일과 무관해 처음 `GameData`로 한 번만 만든다(`remember` 키 없음).
  - 완료 플래그를 동기로 읽어 RN의 "확인 중" 상태가 없다 — 첫 프레임부터 설치 화면 여부가 정해지고, 메인 UI는 항상 아래에 그려진다.
  - 애니메이션은 시스템 배율 무시(`RealTime`) — 개발자 옵션 배율이 달라도 RN과 같은 길이.
- 사용자가 볼 것: 위 **사용자 확인** 세 줄(첫 설치는 앱 데이터 지우기 후 실행).
