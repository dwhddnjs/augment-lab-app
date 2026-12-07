---
id: W-20
title: 홈
wave: W2
status: done
depends: W-12b, W-14, W-15
owns: web/src/features/home/
spec: home-builds.md §1
rn: src/features/builds/screens/home-screen.tsx, src/features/builds/components/{start-card,empty-build-card}.tsx
app: I-20
---

# W-20 홈

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
홈 화면을 만든다. TopTierSection은 스텁을 끼워 둔다(W-30이 채운다).

## 체크리스트
- [x] StartCard — 무대 조명 4겹, 타일 96×92, 순서 `DRAFT_EVENT_IDS` → `LINEUP`, 연타 방지
- [x] 최근 빌드(최대 8, 가로 스크롤, 전체 보기)
- [x] EmptyBuildCard → 모드 선택
- [x] TopTierSection 자리

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-20` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 타일을 누르면 챔피언 선택이 열리고 헤드라이너가 넘어간다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `features/home/HomePage.tsx` — 제목 h1 "메인" · StartCard(다크 고정 `data-theme="dark"`, 바탕 `--hero-card-base` + 무대 조명 4겹 radial(34% 70% at 13·38·63·88% −14%, `--stage-alpha-light`), 타일 96×92 radial wash(`--stage-alpha-wash`) + `HeadlinerLogo plain`(그림 40, K/DA는 타일 폭에 맞춤) + 이름 11/14 헤드라이너색) · 최근 빌드(최대 8, 폭 148 `BuildCard` 가로 스크롤, 전체 보기 → `/builds`, 길게 누름·삭제 버튼 → `ConfirmDeleteBuild`) · 빈 카드(점선, 누르면 `?launch=mode`) · `TopTierSection`.
- 타일 → `nav.launch('aram', id)`(챔피언 선택 + 헤드라이너). 연타 방지: `?launch=`가 떠 있는 동안 무시 + ref 플래그(닫히면 풂).
- `LINEUP`(export): `DRAFT_EVENT_IDS` 먼저 → 나머지, 테스트 `home.test.ts`.
- 데스크톱은 본문 여백 32(상단 바와 맞춤), 캐러셀은 본문 여백만큼 밖으로 나간다(앱과 같음).
- 화면 확인(Playwright 헤드리스, 자기 포트 5199, 1440·iPhone 15): 타일 13(첫 K/DA), 빈 카드 → `/home?launch=mode`, 타일 두 번 클릭 → `/home?launch=aram&headliner=pentakill` 한 번(history 3), 빌드 10개 넣으면 카드 8, S티어 26, 콘솔 오류 0.
- 사용자가 볼 것: 타일 → 챔피언 선택(W-23 이후 실제 화면) → 헤드라이너 넘어가는지.
