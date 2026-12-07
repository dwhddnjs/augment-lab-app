---
id: W-42
title: 증강 도감
wave: W3
status: todo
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
- [ ] 목록: 희귀도 필터·초성 검색·카드 그리드
- [ ] 상세: 설명·희귀도·잘 맞는 챔피언(티어리스트 추천 순)
- [ ] ItemList JSON-LD
- [ ] 모르는 id → 404

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-42` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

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
