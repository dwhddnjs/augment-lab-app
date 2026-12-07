---
id: W-42
title: 증강 도감
wave: W3
status: done
depends: W-02b, W-11, W-15, W-41
owns: web/src/features/augments/
spec: —(시안 d-Augments)
rn: —
app: —
---

# W-42 증강 도감

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
웹 전용 `/augments`·`/augments/<id>`를 만든다(SEO 롱테일).

## 체크리스트
- [x] 목록: 희귀도 필터·초성 검색·카드 그리드
- [x] 상세: 설명·희귀도·잘 맞는 챔피언(티어리스트 추천 순)
- [x] ItemList JSON-LD
- [x] 모르는 id → 404

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-42` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 시작만 함(5시간 한도 95%로 멈춤)
- 마친 줄: 없음(코드 아직 없음). 선점·워크트리·`npm ci`만.
- 조사해 둔 것:
  - 스텁 `AugmentsPage()`·`AugmentPage({ id })` — 이름·props 유지. 라우트 head는 `seo/head.ts`가 이미 처리(목록 = 빵부스러기, 상세 = 모르는 id면 null).
  - 데이터: `gameData(locale).augmentPool`(칼바람 증강 233), `augmentDisplayName`, `cleanAugmentDescription`, `augmentsById`.
  - 모르는 id → 404: 챔피언 페이지처럼 `throw notFound()`(@tanstack/react-router) — `features/tierlist/champion/TierlistChampionPage.tsx:78` 참고.
  - ItemList JSON-LD: 화면에서 `<JsonLd data={…} />`(`seo/JsonLd.tsx`)로 그린다(head 쪽은 공통 노드만).
  - 잘 맞는 챔피언: `core/tierlist/tiers.ts`(`augmentGroups`·`findTierRow`)로 티어리스트 추천 순 — 증강 → 챔피언 역방향 색인이 필요.
  - 시안: Design 아티팩트 `project/d-Augments.dc.html`(아직 안 읽음).
- 다음에 할 첫 행동: 시안 d-Augments 읽기 → `AugmentsPage`(희귀도 필터 `Segmented`·초성 검색 `SearchField`·카드 그리드 `AppLink to="/augments/$id"`) 작성.
- 주의점: 스모크 e2e `/augments` h1 기대값 = "칼바람 증강 도감"(이미 스텁과 같음 — 바꾸지 말 것). 색 리터럴은 주석에도 쓰지 말 것(no-color-literals 테스트).

### 2026-12-07 · 구현 완료
- 한 일:
  - `augments.ts`(순수 로직): `sortAugments`(프리즘→골드→실버, 이름순) · `filterAugments`(희귀도·초성) · `championFits`(증강 → 그 증강을 추천한 티어리스트 행, 증강 티어 오름차순·같은 티어는 승률 높은 순).
  - `AugmentsPage`: 제목 + "아수라장(증바람) 증강 233개 · {patch} 패치" · 희귀도 `Segmented`(전체 233·실버 71·골드 91·프리즘 71) · `SearchField`(초성) · 카드 그리드(`RarityCardFrame` 164, `AppLink`) · 빈 상태 · ItemList JSON-LD(233개, 로케일 절대 주소).
  - `AugmentPage`: 뒤로 링크 · 카드 220 · 희귀도 라벨(희귀도색) · 이름(h1, 전환 접두 규칙 `augmentDisplayName`) · 설명 · 잘 맞는 챔피언(아이콘·이름·이 증강 승률·`TierMark`, 챔피언 페이지 링크, 모바일 2열·데스크톱 4열). 풀 밖·모르는 id → `throw notFound()`.
- 화면 확인(Playwright 헤드리스, 자기 포트 5243, 1440·iPhone 15): 카드 233, 골드 91, "zzzz" → 빈 상태, 카드 → `/augments/tripleshot`(3연발, 챔피언 16), `/augments/nope` → 404, JSON-LD 2개(공통 빵부스러기 + ItemList). 콘솔 오류 0.
- 테스트: `augments.test.ts`(정렬·필터·초성·추천 챔피언 티어 순).
