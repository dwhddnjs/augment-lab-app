---
id: A-06b
title: 드래프트 표시·회전·닫기 계약
wave: W0
status: done
depends: A-06a
owns: native/android/app/src/main/java/com/augmentlab/app/draft/
spec: app-shell.md §3, android-mapping.md
rn: src/hooks/use-close-draft.ts, src/lib/orientation.ts, src/app/_layout.tsx, docs/verification/2026-11-21-드래프트-회전-전환.md
ios: docs/migration/ios/I-06b-draft-presentation.md
---

# A-06b 드래프트 표시·회전·닫기 계약

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
RN에서 가장 오래 고생한 회전·전환을 네이티브 방식으로 다시 짠다. 목표는 "회전은 진행 중인 전환이 없을 때 한 번만"이다.

## 체크리스트
> iOS 체크리스트를 Android 용어로 고쳐 썼다(android-mapping §5·§6·§7).
- [x] ~~`AppDelegate`~~ → Android는 Manifest `screenOrientation="portrait"` + `requestedOrientation`이 그 자리다(따로 만들 것 없음)
- [x] 회전: `requestedOrientation` — 들어갈 때 `SENSOR_LANDSCAPE`, 닫을 때 `PORTRAIT`. 설정이 실제로 그 방향이 될 때까지(또는 1.5초 안전 타이머) 화면 교체를 미룬다
- [x] `DraftPresenter`: 챔피언 시트 위에 전체 화면 Dialog 창(시트가 별도 창이라). 회전 crossfade(`rotationAnimation`)가 페이드를 맡고, 안쪽에서 칼바람 → 아이템을 0.3초 페이드로 쌓는다. 시스템 바 숨김·밝은 아이콘. 시스템 뒤로가기는 화면이 받고 나머지는 삼킨다
- [x] `CloseDraft.openBuild(id)`: 빌드 상세 push(전환 없음) → 시트 걷기(가려진 채) → 세로 요청 → 세로가 오면 드래프트 창 제거 — 한 번만 돈다
- [x] `CloseDraft.confirmExit(message)`: Material `AlertDialog` → 확인이면 같은 닫기. 회전 crossfade가 페이드를 겸해 가로 홈이 보일 틈이 없다
- [x] 빌드 상세에 `saved`로 들어온 뒤에도 뒤로가기가 평소처럼 슬라이드한다(전환 없는 건 push 한 번뿐 — `StackEntry.animated`, A-06a)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-06b` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 진입: 시트에서 바로 가로 드래프트로 바뀌고, 회전하는 빈 화면이 없다
- [ ] 저장(임시 버튼): 세로 빌드 상세로 **한 번만** 돈다. 세로→가로→세로 흔들림이 없다
- [ ] 나가기: 페이드로 닫히고 홈이 세로다. 가로 홈이 보이는 시간을 적는다
- [ ] 홈에서 기기를 가로로 돌려도 홈은 세로로 남는다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-06b-draft-presentation.md`
- iOS 승격 후보:
  - **I-00 `native/ios/Makefile`**: 워크트리마다 `.build/ios`(SPM checkout + derivedData, 약 4.7GB)가 새로 생긴다. 4세션 병렬 작업 중 디스크가 가득 차(ENOSPC) 모든 세션이 멈췄다.
    - 제안: `-clonedSourcePackagesDirPath`를 메인 저장소의 공용 경로(예: `$(git rev-parse --git-common-dir)/../.build/spm`)로 둔다.
    - 당장은 우회하고 있다: `make build DERIVED=<이미 빌드한 워크트리>/.build/ios`로 세션마다 캐시 하나만 쓴다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · 드래프트 표시·회전·닫기 완료
**한 일** (`app/draft/` 2개, `make build`·`make test` 통과)
- `DraftPresenter`
  - **창**: 챔피언 시트(ModalBottomSheet)가 별도 창이라 루트 트리에 그리면 시트 **밑**에 깔린다 → 드래프트를 전체 화면 `Dialog` 창으로 띄운다(iOS fullScreen과 같은 구조). 어둡게 깔기 없음, 창 애니메이션 없음, 노치 쪽까지, 드래프트가 보일 때만 시스템 바 숨김(스와이프로 잠깐) + 밝은 아이콘.
  - **회전**: `start` → `SENSOR_LANDSCAPE` 요청. 창은 바로 띄우되 **가로 설정이 올 때까지 투명**(시트가 그대로 보인다) → 가로가 온 프레임에 드래프트를 드러낸다. 회전 중 화면은 시스템이 얼려 두었다가 `ROTATION_ANIMATION_CROSSFADE`로 넘긴다 → 도는 빈 화면이 없다.
  - **닫기**(`close`, 모든 경로가 여기): 확인창 정리 → 시트 걷기(불투명 드래프트가 가리고 있다) → `PORTRAIT` 요청 → 드래프트를 그대로 두다가 세로 설정이 온 프레임에 그리지 않고 → 다음 프레임에 창 제거.
  - 안전 타이머 1.5초: 방향 요청이 무시되는 기기(targetSdk 36 태블릿·멀티 윈도)에서 마냥 기다리지 않는다.
  - 칼바람 → 아이템: 같은 창 안에서 위에 쌓고 0.3초 페이드. 아래 칼바람은 살아 있다. 딥링크로 아이템만 들어오면 아이템만.
  - 연타 가드: 떠 있으면 `start` 무시, 아이템 위에 아이템 무시, 닫는 중이면 무시.
  - `confirm(...)`: Material `AlertDialog`(취소 = text.primary, 확인 = status.danger). 바깥 탭·뒤로 = 취소.
  - `screenName`: 맨 위 층의 `/aram`·`/aram-items`·`/custom`.
- `CloseDraft`: `openBuild` = 빌드 상세 `push(animated = false)` → `close()`. `confirmExit` = `confirm` → `close()`.

**RN·iOS와 다른 점**
- 저장 경로의 "가로 붙잡기(1.5초 타이머) → push 끝에 세로 해제"가 필요 없다. 전환 없는 push가 즉시 끝나고, 화면 교체를 회전 정착에 묶었기 때문이다. 흔들림(세로→가로→세로)의 원인이던 "push 진행 중 회전"이 생길 수 없다.
- 나가기: RN은 닫힌 뒤에 돌아서 가로 홈이 0.5초 보였다. 여기서는 드래프트를 덮은 채 세로를 기다렸다가 걷어서 가로 홈이 그려질 프레임 자체가 없다.

**주의점 (다음 작업)**
- **드래프트 화면(A-25b·A-28·A-29d)은 시스템 뒤로가기를 직접 받는다**: `BackHandler { router.closeDraft.confirmExit(title, message, cancel, ok) }`. 받지 않으면 presenter가 삼킨다(밑의 시트·스택이 드래프트 뒤에서 닫히지 않게). 지금 스텁 3개는 뒤로가기에 반응하지 않는 게 정상이다.
- 드래프트 화면은 Dialog 창 안이라 `LocalView`가 활동 창이 아니다. 인셋은 `WindowInsets.safeDrawing`으로 처리한다(시스템 바는 숨겨져 있고 노치 쪽이 남는다).
- 위에 확인창 말고 다른 창을 띄우면(바텀시트 등) 그 창의 시스템 바 처리를 따로 해야 한다.
- 회전 crossfade는 "최상단 전체 화면 창" 값이 쓰인다(드래프트 창에 걸었다). 기기·OS 버전에 따라 회전 애니메이션이 다르게 보일 수 있다 → 사용자 확인에서 본다.
- 실기기·에뮬레이터 실행은 하지 않았다(세션 규칙). 화면 교체 타이밍은 사용자 확인 4줄로 본다.

**사용자가 볼 것**: 위 **사용자 확인** 4줄. 경로: `+` → 칼바람 → 챔피언 시트 "시작(Ahri)" → 칼바람 스텁 → "아이템 선택으로" / "저장(가짜 id)" / "나가기". 나가기 확인창의 "취소"도 눌러 본다. 3버튼 내비·제스처 내비 둘 다.
