---
id: A-32
title: 마이페이지
wave: W2
status: done
depends: A-03, A-06a, A-15
owns: native/android/app/src/main/java/com/augmentlab/feature/mypage/
spec: mypage.md §1, android-mapping.md
rn: src/features/mypage/screens/mypage-screen.tsx
ios: docs/migration/ios/I-32-mypage.md
---

# A-32 마이페이지

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
설정 화면을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] List insetGrouped 스타일
- [x] 테마·언어 Picker
- [x] 데이터 관리 행
- [x] 정보: 버전·패치·GitHub(SFSafariViewController)·메일(RN 원본 주소)·Riot 고지

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-32` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 테마를 바꾸면 즉시 전체 반영
- [ ] 언어를 바꾸면 재시작 없이 전체 반영

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-32-mypage.md`
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-04 마이페이지·데이터 관리 행: 행 오른쪽 값(앱 버전·패치)과 쉐브론이 RN보다 흐리다(RN은 값 흰색·쉐브론 밝음). 테마·언어 행은 행 오른쪽 값만 눌러야 메뉴가 열린다(RN은 행 전체). 데이터 관리 제목이 RN은 가운데, 네이티브는 왼쪽.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- (의존성) GitHub 앱 안 브라우저: `androidx.browser`가 없어 Custom Tabs 프로토콜 extra(`android.support.customtabs.extra.SESSION`)만 넣은 VIEW 인텐트로 연다. Chrome 등 지원 브라우저면 탭으로, 아니면 일반 브라우저. 툴바 색 등을 맞추려면 라이브러리 추가를 합의할 것.
- insetGrouped 그룹(`Group`·`Divider`)과 Picker 행 — 데이터 관리(A-33)도 같은 모양을 쓴다. 두 곳이 같으면 `ui/common`으로 올린다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-32 완료
- **`MyPageScreen`**(큰 제목은 셸): 세로 스크롤, 좌우 16. insetGrouped 흉내 — 섹션 머리·꼬리 footnote 13 `text.secondary`, 둥근 `surface.raised` 카드(radius lg), 행 사이 hairline `border.default`(글자 아래부터, 시작 54).
- **일반**: 테마·언어 Picker = 행 전체를 누르면 `DropdownMenu`(I-41-04), 값은 accent + `unfold-more-horizontal`, 메뉴에서 고른 항목에 ✓. `settings.theme = …`/`settings.locale = …` → 셸이 즉시 반영(MainActivity가 로케일 바뀌면 GameData를 다시 읽는다). 데이터 관리 → `router.push(StackRoute.Data)`.
- **정보**: 앱 버전(`versionName`), 패치(`data.version.patch`), GitHub(앱 안 브라우저 — 위 승격 후보), 피드백(`mailto:` RN 주소 그대로, 메일 앱이 없으면 무시), footer Riot 고지(RN 원문).
- 아이콘 SF 이름은 mapping §3 표대로 MCI로 바뀐다(`Sf(...)`).
- **확인**: `make build` 통과. 사용자 확인 2줄 + GitHub가 앱 안 탭으로 열리는지, 피드백이 메일 앱을 여는지.
