---
id: W-31
title: 티어리스트 챔피언 페이지
wave: W2
status: done
depends: W-02b, W-11, W-13, W-15
owns: web/src/features/tierlist/champion/
spec: tierlist.md §2, design-system.md §3.7
rn: src/features/tierlist/screens/tierlist-champion-screen.tsx, src/features/tierlist/hooks/*
app: I-31
---

# W-31 티어리스트 챔피언 페이지

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`/tierlist/<챔피언>` 페이지를 만든다(SEO 롱테일).

## 체크리스트
- [x] 헤더(아이콘·이름·태그·TierMark·승률·픽률)
- [x] 증강 그룹 prismatic→gold→silver, 6개 미리보기 + 펼치기(맨 위 스크롤 → 50ms마다 12개)
- [x] 아이템: 스펠 pill·빌드 순서·상황별
- [x] `key={champion}`, 모르는 slug → 404
- [x] 뒤로: 갈 곳 없으면 목록

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-31` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `app/nav.tsx` `useAppNav().back(fallback?: AppPath)`: 갈 곳이 없을 때 갈 경로를 받게 하면, 이 페이지의 `useBack`(`useRouter` 직접 사용)을 지울 수 있다.
- `championSlug`가 `app/nav.tsx`와 `seo/site.ts`에 둘 다 있다. 한쪽이 다른 쪽을 다시 export하게 정리한다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
### 2026-12-07 · 완료 (세션 web-plan)
- **한 일**: `TierlistChampionPage`(+ `champion.module.css`, 테스트 2개). Android `TierlistChampionScreen`의 값을 옮겼다.
  - **헤더**: 초상화 72(옆 글 세 줄 높이, 테두리 1.5는 티어색, 모서리 lg), TierMark 26(모서리 md), 이름 h1(heading), 역할(caption), 승률(accent)·픽률(secondary)
  - **증강**
    - prismatic → gold → silver 순서, 그룹마다 6개
    - "모든 증강 보기": 맨 위로 스크롤한 뒤 50ms마다 12개씩 붙인다. 새 카드는 220ms 페이드(줄임 모드면 없음). 다시 누르면 6개로 접힌다
    - 카드: raised, padding 8, 오른쪽 2.5 티어색 선, 아이콘 40 + 등급 배지 18(테두리는 dark 희귀도색), 이름 2줄
  - **아이템**: 추천 스펠 pill(아이콘 24 + 픽률), 빌드 순서, 상황별 아이템(아이콘 44, 모서리 md, 이름은 alt·툴팁)
  - **없는 경우**: 모르는 slug는 `notFound()`, 티어 행이 없으면 안내 문구
  - **뒤로**: `history.canGoBack()`이면 back, 아니면 `/tierlist`
- **웹 적응**
  - 모바일(<768)·폰 가로: 앱 시트 세로 배치(뒤로 유리 원 + 큰 제목 "챔피언 정보" 28/34 + 헤더 → 증강 2열 → 아이템), 펼치기 버튼은 증강 아래(높이 38)
  - 데스크톱: 시안 d-TierChampion 배치(경로 "티어리스트 › 이름", 왼쪽 380에 헤더·드래프트 버튼·아이템, 오른쪽 증강 3열, 펼치기는 제목 줄 오른쪽)
  - 크기는 시안이 아니라 앱 값을 썼다(시안 초상화 96·아이콘 52 → 앱 72·40·44)
  - 증강 카드는 `/augments/<id>` 링크다(내부 링크 → 크롤). 앱 카드는 누를 수 없다
  - "이 챔피언으로 드래프트" 버튼(시안): `startAram({ champion })`. 모바일에서는 맨 아래에 둔다
- **확인**
  - typecheck, vitest 263, build + check-dist(833/818), e2e 52 통과
  - 프리렌더 `tierlist/yasuo.html`에 증강 링크 18개가 들어 있다(색인용 본문)
  - herdr-web-browser 1440: 2단 배치, 펼치기 18 → 124장 → 접기, 콘솔 오류 0
  - herdr-web-browser 393: 처음에 데스크톱의 `align-items:start`가 남아 섹션이 줄어든 것을 발견해 고쳤다. 섹션 폭 361, 카드 177×56, 펼치기 높이 38(앱 값과 같다)
  - `/en/tierlist/nobody`는 404 화면, 히스토리 없이 뒤로를 누르면 `/en/tierlist`
- **주의점**
  - slug는 `app/nav.tsx`의 `championSlug`를 쓴다(`seo/site.ts`에 같은 함수가 있다. 하나로 합치는 것은 승격 후보)
  - 뒤로 판단에 `useRouter().history.canGoBack()`을 직접 쓴다. `useAppNav().back()`은 갈 곳이 없으면 홈으로 가서 spec(목록)과 다르다

