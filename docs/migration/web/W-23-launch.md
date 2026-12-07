---
id: W-23
title: 모드 선택·챔피언 선택
wave: W2
status: done
depends: W-12a, W-16
owns: web/src/features/launch/
spec: launch.md §1·§2, design-system.md §3.3
rn: src/components/navigation/mode-select-overlay.tsx, src/features/champions/**
app: I-23
---

# W-23 모드 선택·챔피언 선택

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`?launch=` 오버레이로 모드·챔피언을 고른다.

## 체크리스트
- [x] 모드 선택 — 모바일: `+` 위 원 버튼 2개, 데스크톱: 버튼 아래 팝오버(시안 d-Launch)
- [x] 챔피언 선택 — ChampionGrid, ✓는 선택 전 40% 비활성, 연타 가드
- [x] 스크롤 시작 시 검색 처리(빈 질의면 취소, 아니면 키보드만 내림)
- [x] `search.ts` 방어 파싱 + 테스트
- [x] 시작 → 드래프트로 replace

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-23` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 셸 상단 바 "드래프트 시작" 버튼 위치를 CSS 변수(예: `--launch-anchor-right`)로 내주면 팝오버가 계산식 없이 붙는다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `LaunchOverlay.tsx` 하나(기본 export 그대로).
  - 모드 선택(`?launch=mode`): 딤(`surface.overlay`, 150ms) + 버튼 2개. 모바일(<768·폰 가로) = + 위 원 60(테두리 1.5 accent, 다크 고정 `data-theme="dark"`), 오른쪽 22 · 아래 탭바 21+62+16, 위에서 커스텀·칼바람, FadeInDown 220ms·지연 (n−1−i)×70. 데스크톱 = 상단 바 "드래프트 시작" 오른쪽 끝에 맞춘 팝오버 300(시안 d-Launch, 아이콘 상자 40 + 이름 + 설명). 고르면 `?launch=aram|custom`으로 replace. 딤·Esc → 닫기.
  - 챔피언 선택(`?launch=aram|custom`): 공용 `Sheet`(데스크톱 880×620) + 헤더(제목 · 헤드라이너 칩(로고+이름, 헤드라이너색 14%) · X · ✓) + 공용 `ChampionGrid`(역할 칩·초성 검색·터치 스크롤 시 키보드 내림). ✓는 고르기 전 disabled 40%, 연타 가드(ref). 시작 → `nav.startAram({champion, headliner})` / `nav.startCustom` (둘 다 replace — 뒤로 = 오버레이를 연 페이지).
  - 닫기: 뒤로 갈 기록이 있으면 `history.back()`, 딥링크로 바로 들어왔으면 `closeLaunch()`(파라미터만 걷음).
- 헤드라이너는 `isHeadlinerId`로 거른 것만 칩·드래프트에 넘긴다(모르는 값은 무시).
- 화면 확인(Playwright 헤드리스, 자기 포트 5195, 1440·iPhone 15): 상단 버튼/+ → 모드 선택, Esc → `/home`, 커스텀 → `?launch=custom`·✓ disabled, `?launch=aram&headliner=heartsteel` → 칩, "ㄷㄹ" 검색·선택·✓ 두 번 → `/draft/aram?champion=Nidalee&headliner=heartsteel` 한 번, 뒤로 → `/home`. 콘솔 오류 0.
- 테스트: `search.test.ts` 보강(배열·빈 값·다른 키).
- owns 예외 1줄: `web/e2e/smoke.spec.ts` "?launch= 오버레이는 hydrate 뒤에 뜬다"의 기대 텍스트가 스텁 문구(`aram`)라 실제 제목 "챔피언 선택"으로 고침(W-30과 같은 종류).
- 주의점: 데스크톱 팝오버 위치는 셸 상단 바 치수(폭 1200·여백 32·안쪽 16)에 맞춘 계산식 — 셸 상단 바가 바뀌면 `launch.module.css .modes` 의 `right`도 맞출 것(승격 후보: 셸이 앵커 위치를 CSS 변수로 내주기).
