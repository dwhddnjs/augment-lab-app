---
id: W-25b
title: 칼바람 화면 조립
wave: W2
status: done
depends: W-24, W-25a, W-26, W-27, W-06
owns: web/src/features/aram/screen/, web/src/features/aram/AramPage.tsx, web/src/features/aram/search.ts
spec: aram.md §1·§3, design-system.md §3.5
rn: src/features/aram/screens/*
app: I-25b
---

# W-25b 칼바람 화면 조립

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
칼바람 화면을 조립한다.

## 체크리스트
- [x] 헤더(나가기·로고·라운드·픽 현황)
- [x] CardRow·선택/리롤 연출·busy 가드
- [x] 가로 배치(데스크톱·폰 가로) / 세로 배치(시안 m-Aram)
- [x] 키보드 1·2·3 선택, Esc 나가기
- [x] `?seed` 결정론 + `search.ts` 테스트

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-25b` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 폰을 돌려도 진행 상태가 그대로다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 스크린 리더 전용 클래스(`.srOnly`)가 공용에 없어 `screen/aram-screen.module.css`에 뒀다. 다른 화면도 숨은 제목이 필요하면 `design/tokens.css`(또는 ui/common)로 올릴 후보.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 완료
**한 일**
- `AramPage` → `screen/AramScreen.tsx`. 엔진 `AramDraft`는 `useRef` 하나(`?seed=`면 `seededRandom(seed)`), 다시 그리기는 연출 상태(`useCardPickAnim`의 setState)가 맡아 따로 `useReducer` 카운터는 두지 않았다. 주소(챔피언·헤드라이너·seed)가 바뀌면 key로 새 판.
- 헤더: glass X(`nav.back()` — 셸이 나가기 확인) · 헤드라이너 로고(pill 왼쪽 바깥, 잉크 32) + "라운드 / 스킬 강화" pill + 라운드 점 `n / total`(열혈 팬은 5) · glass 목록 버튼 → `PickDrawer`.
- 등장 연출 `HeadlinerReveal`이 먼저 덮고, `onDone` 뒤에 카드를 마운트(flip 등장).
- `screen/useCardPickAnim.ts`: iOS `CardPickAnim` 그대로 — pick 380ms 뒤 commit(떠나면 고른 모습 그대로 멈춤·busy 유지), reroll 220ms 뒤 교체(그 슬롯만 fade), busy 가드(두 손가락·두 키), 펼쳐지는 중인 카드는 고를 수 없음(index×90+380ms). 언마운트 때 타이머 해제.
- 연출은 CSS 키프레임(`aram-screen.module.css`): flip(opacity 160·rotateY 90→0 380 out-cubic, index×90), fade(200/240·scale 0.96), 고름 1→1.05→1(120/90), 안 고름 280ms·0.94, 리롤 200ms·0.96. 동작 줄이기면 flip 대신 fade. `disabled`에 연출 중(`animating` = exit≠none)을 넘긴다.
- 배치: 데스크톱·폰 가로 = 앱 가로(`cardWidthFor(창 폭, 창 높이, …, cardCount)`, 카드 위 `round(H×0.07)`), 폰 세로(폭 <768·세로) = 시안 m-Aram — `screen/PortraitRows.tsx`의 가로 줄 카드(등급 테두리·`AugmentTile` 56·이름·설명 3줄·HEARTSTEEL 효과 줄·스티커 얼굴·K/DA/Worlds 작은 로고) + 오른쪽 리롤. 펜타킬 스킬도 세로에선 줄(`SkillIcon`·스킬 문구). 상태는 루트에 있어 돌려도 판이 이어진다.
- 키보드: 1·2·3(·4) 선택(스킬 선택 중엔 스킬), Esc = `nav.back()`. `<dialog>`(서랍·확인창)가 열려 있거나 등장 연출 중이면 무시. Esc는 `preventDefault` — 안 하면 같은 Esc가 방금 뜬 나가기 확인을 Chrome이 바로 닫았다.
- 끝: `nav.items({ champion, picked: ids, transmuted: 전환 ids, headliner: progress })`(replace).
- `search.ts`: 헤드라이너는 `isHeadlinerId`로 거른다(모르면 무작위), seed 빈 값 버림. 챔피언은 데이터로(`resolveChampionId` — id·소문자 slug), 모르거나 없으면 `nav.launch('aram', headliner)`로 챔피언 선택을 띄운다(고르면 같은 주소로 다시 시작).
- 프리페치: 등장 연출 동안 현재 카드 아이콘(체인 첫 주소)·펜타킬 스펠 아이콘을 `new Image()`로.
- 숨은 `<h1>`(스크린 리더·E2E 스모크의 h1 검사).
- 테스트 `screen/aram-screen.test.ts`: search 헤드라이너·seed, 같은 시드 = 같은 판(카드·스티커·리롤·픽), 챔피언 id/slug, 숫자 키 → 슬롯.

**공개 API**: 없음(피처 내부). `AramPage({ search })` 시그니처 그대로.

**화면 확인**(Playwright 헤드리스, 자기 dev 포트 5234): 데스크톱 1440×900 HEARTSTEEL(스티커 얼굴·효과 줄)·K/DA, 키 2로 고름 → 1/4, 리롤 → 잠김·fade 교체, 4픽 → `/draft/items`; Esc → 나가기 확인 열림, 서랍 열고 Esc → 서랍만 닫힘(주소 그대로); 챔피언 없이 → `?launch=aram`. 390×844 HEARTSTEEL·K/DA 보너스(4/4)·펜타킬 스킬 줄·마에스트로 4줄. 844×390 펜타킬 스킬 카드·HEARTSTEEL 가로 — 화면 안에 들어감. 콘솔 오류 0.

**주의점**
- 폰 세로 스킬 카드 폭(W-25a 메모): 세로에선 `SkillCard`를 쓰지 않고 줄 카드로 그려 해당 없음. 가로(844×390, 폭 140)에선 본문이 들어간다.
- 세로 줄 카드는 시안 배치를 따랐고 글자는 토큰 타이포(이름 16/24 bold, 설명 14/20). 카드 안은 모드와 무관하게 어둡다(`data-theme="dark"`), 그림자만 페이지 모드.
- 세로/가로 판정은 JS(`폭 <768 && 높이 > 폭`)와 헤더 CSS(`max-width:767px and orientation:portrait`)가 같은 기준.
- 앱처럼 라운드 표시는 "끝낸 라운드 수"(시작 0 / 4).

**사용자가 볼 것**
- 폰을 돌려도 진행 상태가 그대로인지(사용자 확인 항목).
- 폰 세로 줄 카드 모양(시안 m-Aram 근사)과 데스크톱 카드 행·연출 속도.
