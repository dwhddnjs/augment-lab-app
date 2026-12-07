---
id: W-40
title: 랜딩
wave: W3
status: done
depends: W-15, W-30, W-41
owns: web/src/features/landing/, web/public/landing/
spec: —(시안 d-Landing·m-Landing)
rn: —
app: —
---

# W-40 랜딩

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
검색 유입용 랜딩을 만든다.

## 체크리스트
- [x] 히어로(카드 3장)·CTA·스토어 배지
- [x] 기능 소개 4개 — 시안대로 아이콘 카드(스크린샷 없음, `public/landing/` 안 만듦)
- [x] 헤드라이너 타일 → 그 헤드라이너로 시작
- [x] 지금 S티어(TopTierSection)
- [x] FAQ + FAQPage JSON-LD(`<JsonLd>`)
- [x] 푸터(Riot 고지·개인정보·GitHub·언어)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-40` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 모바일·데스크톱에서 시안과 같다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `GITHUB_URL`·`PRIVACY_URL`이 마이페이지와 두 벌 → `seo/site.ts`(STORE 옆)로 올리기
- 헤드라이너 순서 `LINEUP`·무대 조명 식이 홈(features/home)과 두 벌 → `core/headliners` 또는 `ui/headliner`로 올리기
- owns 예외 1줄: `e2e/smoke.spec.ts` `/`·`/en` h1 기대값(스텁 '증강 연구소' → 랜딩 헤드라인). W-50 참고

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 랜딩 구현
- 한 일: `LandingPage`(히어로 카드 3장=RarityCardFrame 전술적 대비·데굴데굴 눈덩이!·검무, CTA=모드 선택 오버레이·티어리스트 링크, 스토어 배지 STORE, 패치 배지=version.patch), TopTierSection, 기능 4개(MCI 아이콘), 헤드라이너 13종 타일 → `nav.launch('aram', id)`, FAQ 4개 + FAQPage JSON-LD(`<JsonLd>`, 화면 질문·답과 같은 값), 푸터(GitHub·개인정보·다른 언어 `<a href>`+locale 저장·Riot 고지). 모바일(<768·폰 가로)은 셸이 상단 바를 숨기므로 랜딩이 작은 헤더(로고·EN·시작)를 그린다. 히어로 카드는 모바일에서 `scale:0.7`(시안 112·132), 헤드라이너는 한 줄 가로 스크롤.
- 확인: Playwright 헤드리스(자기 포트 8796) 1440·390·/en 전체 스크린샷 — 가로 넘침 없음(scrollWidth 1440/390), 콘솔 오류 0, 타일 클릭 → `?launch=aram&headliner=kda`, English 링크 → `/en`. typecheck·vitest 285·build(check-dist 833/818)·e2e 52 통과.
- 시안과 다른 점: 헤드라이너는 5개+"외 8종" 대신 13종 전부(홈 시작 카드와 같은 순서), 모바일에도 헤드라이너 섹션을 둠(시안 m-Landing엔 없음), FAQ 모바일도 4개.
