---
id: A-06a
title: 셸·탭·라우터·스텁
wave: W0
status: todo
depends: A-01, A-03, A-07
owns: native/android/app/src/main/java/com/augmentlab/app/shell/
stubs: native/android/app/src/main/java/com/augmentlab/app/draft/DraftPresenter.kt (→ A-06b), native/android/app/src/main/java/com/augmentlab/app/draft/CloseDraft.kt (→ A-06b), native/android/app/src/main/java/com/augmentlab/app/boot/Boot.kt (→ A-06c), native/android/app/src/main/java/com/augmentlab/feature/home/HomeScreen.kt (→ A-20), native/android/app/src/main/java/com/augmentlab/feature/buildlist/BuildListScreen.kt (→ A-21), native/android/app/src/main/java/com/augmentlab/feature/builddetail/BuildDetailScreen.kt (→ A-22), native/android/app/src/main/java/com/augmentlab/feature/launch/ModeSelectOverlay.kt (→ A-23), native/android/app/src/main/java/com/augmentlab/feature/launch/ChampionSelectScreen.kt (→ A-23), native/android/app/src/main/java/com/augmentlab/feature/aram/screen/AramScreen.kt (→ A-25b), native/android/app/src/main/java/com/augmentlab/feature/itemselect/ItemSelectScreen.kt (→ A-28), native/android/app/src/main/java/com/augmentlab/feature/custom/screen/CustomScreen.kt (→ A-29d), native/android/app/src/main/java/com/augmentlab/feature/tierlist/list/TierlistScreen.kt (→ A-30), native/android/app/src/main/java/com/augmentlab/feature/tierlist/list/TopTierSection.kt (→ A-30), native/android/app/src/main/java/com/augmentlab/feature/tierlist/champion/TierlistChampionScreen.kt (→ A-31), native/android/app/src/main/java/com/augmentlab/feature/mypage/MyPageScreen.kt (→ A-32), native/android/app/src/main/java/com/augmentlab/feature/datamanage/DataManageScreen.kt (→ A-33)
spec: app-shell.md §1~§4·§7, design-system.md §2.10, android-mapping.md
rn: src/app/_layout.tsx, src/app/(tabs)/**, src/components/navigation/{app-tabs,custom-tabs,stack-screen-options}.tsx
ios: docs/migration/ios/I-06a-shell-router.md
---

# A-06a 셸·탭·라우터·스텁

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
앱 뼈대와 화면 이동 계약을 만든다. **모든 피처 진입 View를 시그니처 고정 스텁으로 먼저 만들어** W2 작업이 서로 기다리지 않게 한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] `AugmentLabApp`(@main, I-00 스텁 인수): AppSettings 주입, 테마 적용, `Boot.start()` 호출, `@UIApplicationDelegateAdaptor(AppDelegate.self)`
- [ ] `Route` enum(전 라우트 + 파라미터 타입 `AramParams`·`ItemSelectParams` 등) + `augmentlab://` URL 파싱(방어적)
- [ ] `@Observable Router`
    - 탭 선택, 탭별 NavigationPath
    - 시트(챔피언 선택·티어리스트 챔피언), 모드 선택 오버레이
    - `startDraft` / `pushItems`는 `DraftPresenter`(I-06b)에 위임
    - `back`, `selectTab`
- [ ] 탭
    - iOS 26+: `TabView` + `Tab(role: .search)` `+`(누르면 오버레이)
    - 26 미만: CustomTabBar(§2.10)
- [ ] 탭별 NavigationStack: 큰 제목, tint accent, 그림자 없음, 뒤로 버튼 화살표만
- [ ] 화면 표시 → `Analytics.trackScreen` (app-shell §7의 문자열 그대로)
- [ ] **스텁 생성**(시그니처 고정, 본문은 화면 이름 Text). 파일 목록은 frontmatter `stubs`. 만든 뒤에는 각 작업이 소유한다.
- [ ] 드래프트 스텁 3개(칼바람·아이템·커스텀)에는 임시 버튼 "저장(가짜 id)"·"나가기"를 넣어 `CloseDraft`를 부르게 한다. I-06b 흐름 확인용이고, 각 피처 작업이 지운다.
- [ ] `CloseDraft`·`DraftPresenter`는 시그니처만 있는 스텁으로 만든다(구현은 I-06b).

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-06a` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 탭 3개와 `+`: iOS 26 에뮬레이터와 iOS 18 에뮬레이터 둘 다 RN과 같은 모양이다
- [ ] 큰 제목이 스크롤에 따라 접힌다
- [ ] `xcrun simctl openurl booted augmentlab://build/abc`로 빌드 상세 스텁이 열린다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-06a-shell-router.md`
- iOS 승격 후보:
  - 없음. 공용 파일은 건드리지 않았다.
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-05 탭바 티어리스트 아이콘: 티어리스트 탭 아이콘이 RN은 외곽선 막대(비활성)인데 네이티브는 채운 막대다(4가지 설정 모두).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
