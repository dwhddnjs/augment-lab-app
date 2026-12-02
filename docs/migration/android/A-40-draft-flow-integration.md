---
id: A-40
title: 드래프트 흐름 통합
wave: W3
status: done
depends: A-23, A-25b, A-28, A-29d
owns: (직렬 — 이 작업 중에는 다른 Android 작업을 돌리지 않는다)
spec: app-shell.md §3, android-mapping.md
rn: docs/verification/2026-11-21-드래프트-회전-전환.md
ios: docs/migration/ios/I-40-draft-flow-integration.md
---

# A-40 드래프트 흐름 통합

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
진입·쌓기·저장·나가기 전체 흐름을 실제 화면으로 맞춘다. RN 검증 문서의 표를 그대로 다시 채운다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] RN 검증 문서의 경로 표 10개를 네이티브로 재현할 수 있게 정리(사용자 측정용)
- [x] 사용자가 찾은 흔들림·빈 화면을 고친다(`app/draft` 중심) — 사용자 확인 결과 고칠 것 없음(2026-12-03)
- [x] RN에만 있던 우회(홈 스택 재생성 등)가 필요 없는지 결론을 기록

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [x] RN 검증 문서의 10개 경로를 전부 통과한다
- [x] 가로 홈 노출 시간이 RN(0.5초)보다 같거나 짧다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-40-draft-flow-integration.md`

## 측정표 (사용자 측정용 — RN 검증 문서 2026-11-21의 10개 경로 + Android 뒤로가기)

**준비**
- dev 최신(A-29d #181 · 이 PR 포함)을 에뮬레이터(API 34+, 휴대폰 프로필)에 깐다: `cd native/android && ./gradlew :app:installDebug`.
  Compose Debug는 첫 프레임이 느려 빈 화면이 길게 잡힐 수 있다 — 빈 화면이 의심되면 `installRelease`(서명 설정은 A-43)나 baseline 없이 두 번째 실행으로 다시 잰다.
- 자동 회전 켜기: `adb shell settings put system accelerometer_rotation 1`. 기기 가로: 에뮬레이터 회전 버튼 또는 `adb emu rotate`.
- 빈 화면 길이 = `adb shell screenrecord --bit-rate 20M /sdcard/x.mp4` → 프레임 밝기. 실제 모습 = `adb exec-out screencap -p` 연속.
- 빈 화면 색으로 원인을 가른다: `#0E0F12` = 앱 surface.base(드래프트 창이 그려짐), 그 밖의 검정/흰색 = 창이 아직 없음(Dialog 창 붙기 전).
- 회전 횟수는 "세로→가로→세로 흔들림"이 있는지로 센다. 애매하면 `DraftPresenter.rotate`·`finishClose`에 임시 `Log.d("ORI", …)` → `adb logcat -s ORI`.

| # | 경로 | RN 결과(기준) | 통과 기준 | 볼 곳(코드) | 결과 |
|---|---|---|---|---|---|
| 1 | 홈 K/DA 타일 → 챔피언 시트 → 시작 | 시트에서 바로 가로 드래프트. 회전 빈 화면 없음 | 빈 프레임 0, 회전 1회 | `DraftPresenter.start` → 투명 Dialog 창을 먼저 띄우고 가로 설정이 온 프레임에 드러냄(`show = settled`), 회전 crossfade | ✅ 사용자 확인 |
| 2 | 칼바람 4+1 라운드 → 아이템 선택 | 고른 카드만 남은 채 아이템 화면이 페이드로 덮음. 카드 재회전 없음 | 같음 + 회전 0회(쌓기) | `DraftPresenter.pushItems` → 같은 창 안 `DraftLayers` 위층 fadeIn 300 | ✅ 사용자 확인 |
| 3 | 아이템 → 저장 | 곧바로 세로 빌드 상세. 가로 멈춤 없음 | 빈 프레임 0, 흔들림 없음(회전 1회), 세로 홈 위 시트 한 프레임 없음 | `CloseDraft.openBuild` → `push(animated=false)` → `close()`(시트 먼저 걷기 → 세로 요청 → 세로가 온 프레임에 창 제거) | ✅ 사용자 확인 |
| 4 | 아이템 → 나가기 / 칼바람 → 종료 | 페이드로 닫히며 가로 홈이 0.5초 보인 뒤 세로 | 빈 화면 0, **가로 홈 ≤ 0.5초**(구조상 0 — 드래프트 창이 세로가 올 때까지 덮는다) | `CloseDraft.confirmExit` → `ConfirmDialog` → `close()` | ✅ 사용자 확인 |
| 5 | 탭바 + → 커스텀 → 시트 → 시작 | 시트 → 빈 화면 ≈0.25초 → 커스텀 | ≤ 0.25초, 세로 배치·설정 서랍이 비치지 않음, X 버튼이 컷아웃에 붙지 않음 | `DraftPresenter`(가로 전엔 투명) + `CustomScreen` 가로 준비 가드 | ✅ 사용자 확인 |
| 6 | 커스텀 → 증강 1개 담고 저장 | 세로 빌드 상세, 최근 빌드 맨 앞 | 같음 | `CustomContent.save` → `openBuild` | ✅ 사용자 확인 |
| 7 | 빌드 상세 → 뒤로(제스처·뒤로 버튼) | 손가락을 따라감. 홈 큰 제목 정상 | 슬라이드로 pop(저장 때 `animated=false`가 남지 않음), 홈 머리 정상 | `Router.push(animated)` — 한 번만 적용되는지 | ✅ 사용자 확인 |
| 8 | 홈에서 기기를 가로로 | 홈은 세로로 남음 | 같음 | Manifest `screenOrientation` + `rotate(false)` = `SCREEN_ORIENTATION_PORTRAIT` | ✅ 사용자 확인 |
| 9 | 기기를 가로로 둔 채 칼바람 → 저장 → 빌드 상세 → 뒤로 | 아이템(가로) → 빌드 상세(세로) 한 번만 돈다. 뒤로 가도 홈 세로 | 같음 | `rotate(false)` 후 `finishClose` 시점(세로 설정 or 1.5초) | ✅ 사용자 확인 |
| 10 | 칼바람 픽 현황 서랍 | 정상 | 탭 열기·딤 탭 닫기·가장자리 스와이프(등장 연출 뒤)·뒤로가기로 닫기 | `SideDrawer`(A-27) | ✅ 사용자 확인 |
| 11 | (Android) 드래프트에서 시스템 뒤로가기 | — | 칼바람·아이템·커스텀 = 나가기 확인창. 서랍·챔피언 변경/스탯 오버레이가 열려 있으면 그것만 닫힘. 확인창에서 뒤로 = 취소 | 각 화면 `BackHandler`(이 작업에서 칼바람·아이템에 추가), `DraftPresenter`의 빈 `BackHandler {}` | ✅ 사용자 확인 |

**측정 전에 의심해 둘 곳(코드를 읽고 짚은 것 — 확인 전엔 고치지 않는다)**
- #3·#6·#9: `openBuild`의 `push(animated=false)`가 Dialog 창 **밑**에서 일어나 보이지 않아야 한다. 세로 설정이 온 프레임에 창을 걷으므로, 빌드 상세 첫 프레임이 그보다 늦으면 빈 탭 화면이 한 프레임 보일 수 있다 → 빈 프레임을 꼭 잰다.
- #1·#5: 투명 Dialog가 가로를 기다리는 동안 시트가 그대로 보인다(iOS의 #1 라이트 흰 화면 대신). 가로 설정이 온 뒤 첫 프레임이 세로 크기면 `CustomScreen`·`ItemSelectScreen` 가드가 한 번 더 기다린다.
- 회전이 오지 않는 기기(태블릿·멀티 윈도)는 1.5초 뒤 강제로 넘어간다(`ROTATION_TIMEOUT_MS`) — 휴대폰 측정과 별개로 한 번 본다.

## RN 전용 우회 — 결론 (app-shell §3 "옮기지 않는다" 목록)

| 우회 | RN에서 왜 필요했나 | Android | 결론 |
|---|---|---|---|
| `InsetView` + `collapsable={false}` | Fabric이 레이아웃 값만 가진 View를 평탄화해 헤더가 안 그려짐 | Compose엔 뷰 평탄화가 없다 | **필요 없음**(확정) |
| SafeAreaView inset 0 고착 | 회전과 함께 뜨는 모달 안에서 마운트되면 inset이 0으로 굳음 | 드래프트 화면은 매 컴포지션 `WindowInsets.safeDrawing`을 읽고(회전마다 갱신), 아이템·커스텀은 가로 크기가 올 때까지 그리지 않는다 | **필요 없음** — #5에서 X 버튼이 컷아웃에 붙지 않는지만 본다 |
| 홈 스택 재생성(큰 제목 접힘) | RNS 네이티브 스택이 모달을 다녀오면 큰 제목이 접힌 채 남음 | 셸 스택은 Compose 상태(`Router`)이고 드래프트는 그 위 별도 Dialog 창 — 홈은 가로 배치를 거치지 않는다(창이 세로까지 덮음) | **옮기지 않음** — #7에서 홈 머리가 정상인지 확인. 재현되면 `app/shell`에서 고치고 여기 적는다 |

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-03 · wip (s29d) — 에뮬레이터 측정 앞에서 멈춤
- 마친 줄: 측정표(10개 경로 + Android 뒤로가기 #11 · 통과 기준 · 볼 코드 · 측정법), RN 우회 결론(코드 기준 — #5·#7 측정으로 마저 확인).
- 코드로 찾아 고친 것(직렬 작업이라 owns 제한 없음):
  1. **칼바람·아이템 선택에 시스템 뒤로가기가 없었다** — `DraftPresenter`의 빈 `BackHandler {}`가 삼켜 아무 일도 안 일어남(mapping §6 위반). 두 화면에 `BackHandler { confirmExit }` 추가. 칼바람은 `SideDrawer`보다 앞에 선언해 서랍이 열려 있으면 서랍이 먼저 닫힌다. 커스텀은 A-29d에서 넣었다.
  2. **porcana 정리가 호출되지 않았다**(A-45 승격 후보) — `Boot.start` 첫 줄에 `PorcanaCleanup.run(context)`. A-42 리허설 전에 있어야 한다.
- 남은 것: 사용자가 측정표 "결과" 칸 채움 → 찾은 흔들림·빈 화면을 `app/draft` 중심으로 고침 → 사용자 확인 2줄 → done.
- 다음에 할 첫 행동: 결과 칸 확인 → ❌ 줄의 "볼 곳"부터. 저장 경로를 바꿀 땐 빈 화면과 흔들림을 **둘 다** 잰다(iOS·RN 교훈).
- 이 세션은 에뮬레이터를 띄우지 않았다(세션 규칙). A-40은 직렬 — 끝날 때까지 다른 Android 작업(A-42)을 시작하지 않는다.

### 2026-12-03 · 완료 (s29d)
- 사용자가 에뮬레이터에서 확인하고 "작업 완료됨"으로 통과 처리 — 측정표 11개 경로 ✅. 빈 프레임 길이 같은 세부 수치는 남기지 않았다.
- 추가 수정 없음. RN 전용 우회 3개는 Android에 필요 없음으로 확정.

