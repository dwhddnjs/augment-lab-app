---
id: W-41
title: SEO — head·sitemap·robots·검사
wave: W3
status: todo
depends: W-02a, W-02b, W-03
owns: web/src/seo/, web/scripts/gen-sitemap.ts, web/scripts/check-dist.ts, web/public/robots.txt, web/public/_redirects, web/public/_headers, web/public/og/
spec: —
rn: —
app: —
---

# W-41 SEO — head·sitemap·robots·검사

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
모든 공개 페이지의 메타와 사이트맵을 만든다.

## 체크리스트
- [ ] `headFor(routeId, ctx)` — title·description·canonical·hreflang(ko·en·x-default)·OG·Twitter
- [ ] 공통 JSON-LD(WebSite·MobileApplication·BreadcrumbList)·`<JsonLd>`
- [ ] 프리렌더 경로 목록(챔피언 172×2·증강 233×2·정적)
- [ ] 사이트맵(alternates) — Start 내장 `sitemap` 옵션 우선, 모자라면 `gen-sitemap` · `robots.txt` · 앱 화면 noindex
- [ ] `_redirects`(`/ko/*` 301)·`_headers`(캐시)
- [ ] OG 기본 이미지·소유확인 메타(env)
- [ ] `check-dist` — HTML 수·페이지별 필수 태그·sitemap 집합 = dist 집합

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-41` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
