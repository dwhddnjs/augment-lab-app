---
id: W-41
title: SEO — head·sitemap·robots·검사
wave: W3
status: done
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
- [x] `headFor(routeId, ctx)` — title·description·canonical·hreflang(ko·en·x-default)·OG·Twitter
- [x] 공통 JSON-LD(WebSite·MobileApplication·BreadcrumbList)·`<JsonLd>`
- [x] 프리렌더 경로 목록(챔피언 172×2·증강 233×2·정적)
- [x] 사이트맵(alternates) — Start 내장 `sitemap` 옵션 우선, 모자라면 `gen-sitemap` · `robots.txt` · 앱 화면 noindex
- [x] `_redirects`(`/ko/*` 301)·`_headers`(캐시)
- [x] OG 기본 이미지·소유확인 메타(env)
- [x] `check-dist` — HTML 수·페이지별 필수 태그·sitemap 집합 = dist 집합

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-41` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- **`web/vite.config.ts`(W-00) — 사이트맵 켜기.** 이것이 없으면 `sitemap.xml`이 안 나온다(check-dist가 이 1건으로 실패). 로컬에서 붙여 빌드하면 818개 주소·hreflang이 나오고 check-dist가 통과한다.
  ```diff
   import { prerenderPages } from './src/seo/prerender-pages.ts'
  +import { SITE } from './src/seo/site.ts'
  …
         pages: prerenderPages(),
  +      sitemap: { enabled: true, host: SITE },
  ```
  부산물로 `dist/client/pages.json`(페이지 목록)도 생긴다. 공개돼도 무해하다.
- **`web/package.json`(W-00) — 빌드 뒤 검사.** `"build": "npm run assets && vite build && node scripts/check-dist.ts"`. 또는 W-50의 e2e 앞에 넣는다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
### 2026-12-07 · 완료 (세션 web-plan)
- **한 일**
  - `seo/site.ts`: `SITE`(https://augmentlab.pages.dev), `STORE`, `localePath`, `absolute`, `championSlug`(id 소문자), `alternates`
  - `seo/head.ts` `headFor`
    - 공개 페이지: title·description(155자 이내)·canonical·hreflang ko/en/x-default·OG·Twitter·JSON-LD
    - JSON-LD: 랜딩은 WebSite + MobileApplication, 티어리스트·챔피언·도감·증강은 BreadcrumbList
    - 앱 화면, 모르는 챔피언 slug·증강 id: noindex
    - 소유확인 메타는 랜딩에만, env 값이 있을 때만: `VITE_GOOGLE_SITE_VERIFICATION`·`VITE_NAVER_SITE_VERIFICATION`·`VITE_BING_SITE_VERIFICATION`
  - `seo/JsonLd.tsx`: `<JsonLd data>`(W-40 FAQPage·W-42 ItemList용), `jsonLdScript`
  - `seo/prerender-pages.ts`
    - 색인 409 × 2 = 818장(정적 4·챔피언 172·칼바람 증강 233), 앱 셸 7 × 2, 404
    - sitemap 메타(lastmod = `version.json` generatedAt, alternateRefs)
  - `public/`
    - `robots.txt`: 전부 허용 + Sitemap
    - `_headers`: `/assets` immutable 1년, img·fonts 1주, og 1일, nosniff·Referrer-Policy
    - `_redirects`: `/ko` 301
    - `og/ko.png`·`og/en.png`: 스토어 그래픽 1024×500 재사용(A-46 feature 그래픽, 새로 그리지 않음)
  - `scripts/check-dist.ts`: HTML 집합, lang·title·description·canonical·hreflang·OG·noindex, sitemap 집합을 대조한다. `node scripts/check-dist.ts`
  - 테스트: `seo/head.test.ts` 6개
- **확인**
  - typecheck 통과, vitest 250, e2e 52, build 통과(HTML 833장)
  - 사이트맵 승격안을 붙인 빌드에서 check-dist 통과(색인 818). 승격 전 빌드에서는 sitemap 없음 1건만 실패한다
  - wrangler 결과
    - `/ko/tierlist/aatrox` → 301 `/tierlist/aatrox`
    - `/tierlist/nobody` → 404
    - assets는 immutable, nosniff
- **화면**: W-41은 자기 화면이 없다. 데스크톱·390 확인 대신 위의 결과 HTML과 wrangler 응답을 봤다.
- **다른 작업이 쓸 것**
  - 화면이 사이트 주소를 만들 때: `site.ts` `championSlug`·`localePath`·`STORE`
  - FAQ·목록 구조화 데이터: `<JsonLd data={{'@type':'FAQPage', …}}>`
  - 티어리스트 챔피언 링크는 `championSlug(id)`로 만든다. W-31은 이 규칙으로 slug를 찾는다.
- **주의점**
  - `prerender-pages.ts`는 저장소 JSON을 통째로 import한다. 클라이언트 코드에서 import하지 말 것. head는 `site.ts`만 쓴다.
  - `hrefLang`은 React 표기라 HTML에 대문자 L로 나온다. HTML 속성은 대소문자를 가리지 않아 문제없다.
- **사용자가 볼 것**: 배포 뒤 Search Console에 `sitemap.xml`을 제출한다(W-52, 검색 등록은 Google만).

