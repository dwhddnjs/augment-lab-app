---
id: W-32
title: 마이페이지
wave: W2
status: done
depends: W-03, W-15
owns: web/src/features/mypage/
spec: mypage.md §1
rn: src/features/mypage/screens/mypage-screen.tsx
app: I-32
---

# W-32 마이페이지

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
마이페이지를 만든다.

## 체크리스트
- [x] 테마(시스템·라이트·다크)·언어
- [x] 데이터 관리 행
- [x] 정보: 앱 버전 `web · <커밋 해시>`, 패치, 앱 다운로드(App Store·Play), GitHub, 피드백, 개인정보처리방침
- [x] Riot 고지문(앱 원문)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-32` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- **커밋 해시**: `vite.config.ts`(W-00 소유)가 해시를 넣지 않는다. 지금은 `import.meta.env.VITE_COMMIT`(없으면 `dev`)을 읽는다 → 빌드 때 `VITE_COMMIT=${CF_PAGES_COMMIT_SHA:-$(git rev-parse --short HEAD)}`를 넣거나 vite.config `define`으로 올릴 것(W-52 배포 때 함께).
- **Picker 행**: `SettingsRow`가 children을 못 받아 `PickerRow`(정적 행 + 투명 `<select>`)를 피처 안에 두었고, 감싼 div 때문에 공용 구분선(`.row + .row::before`)이 끊겨 `mypage.module.css`에 같은 값으로 다시 그렸다 → `ui/common`에 PickerRow로 올릴 후보.
- **섹션 간격 14.45**(Android `IosList.SectionGap`): W-33과 같은 값을 각 피처 CSS에 둠 → `ui/common` 승격 후보.
- **모바일 큰 제목**: 셸(W-06)이 모바일에서 화면 제목을 그리지 않아 피처가 `<h1>`(모바일만)을 단다 → 셸이 그리게 되면 지울 것.
- **아이콘**: `design/Icon.tsx`의 MCI 목록에 `apple`·`google-play`가 없어 앱 다운로드 두 행은 `arrow-down-circle-outline`.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `features/mypage/MypagePage.tsx` — 일반(테마 시스템·라이트·다크 / 언어 한국어·English / 데이터 관리 → `/mypage/data`), 정보(앱 버전 `web · <해시>` / App Store·Google Play에서 받기 / 패치 버전 `version.json` / GitHub / 피드백 mailto / 개인정보처리방침 ko·en), 꼬리글 Riot 고지문(iOS 원문). 문구는 iOS `MyPageScreen` 그대로.
- 테마는 `useThemePreference`(저장 + data-theme 즉시), 언어는 `useSetLocale`(저장 + 경로 이동). Picker는 행 전체를 덮는 투명 `<select>` → 브라우저 기본 메뉴(iOS automatic Picker처럼 행 어디를 눌러도 열림), 키보드 포커스는 행 테두리.
- 앱 다운로드: 한 행에 링크 둘을 못 넣어 두 행으로 나눴다(App Store `id6783073993`, Play `com.porcana`). 바깥 링크는 새 탭.
- 화면 확인(Playwright 헤드리스, 자기 포트 5252, 데스크톱 1440·iPhone 15): 테마 light 선택 → data-theme·theme:v1 = light, 언어 en → `/en/mypage`·locale:v1=en·개인정보 링크 `/privacy/en/`, Manage Data → `/en/mypage/data`. 콘솔 오류 0. 모바일은 큰 제목 "마이페이지" + 셸 탭바, 데스크톱은 상단 바 아래 640 폭 가운데.
- 주의점: 승격 후보 5개(위). 로컬 dev·지금 빌드는 앱 버전이 `web · dev`로 보인다(VITE_COMMIT 미설정).
