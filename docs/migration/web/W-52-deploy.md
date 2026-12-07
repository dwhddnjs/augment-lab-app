---
id: W-52
title: 배포·검색 등록
wave: W4
status: done
depends: W-51
owns: (직렬)
spec: README §배포
rn: —
app: I-43
---

# W-52 배포·검색 등록

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다.

## 목표
Cloudflare Pages에 올리고 검색엔진에 등록한다.

## 체크리스트
- [x] 옛 청크 오류(`vite:preloadError`) 한 번만 새로고침 + 단위 테스트
- [x] 배포 설정 점검(wrangler.toml·_headers·_redirects·SITE·캐시) — 로컬 `wrangler pages dev`로 확인, `npm run deploy` 스크립트
- [x] Pages 프로젝트 연결(`augmentlab.pages.dev`, 선점 시 대안)·`wrangler pages deploy`·프리뷰 확인
- [x] 등록 절차 문서: Google Search Console(2026-12-08 Google만 하기로 — 네이버·Bing·다음·IndexNow 절차는 뺌)
- [x] 스토어 설명·README에 웹 링크 안내 (README 배지·스택 줄. 스토어 메타데이터 파일이 없어 ko·en 문구만 README §배포 5에 — 스토어 입력은 사용자)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [x] Cloudflare 가입·로그인
- [x] Google Search Console 소유확인 코드 입력(`web/.env.production`) → 재배포 → sitemap 제출
- [ ] 스토어 설명에 웹 링크 문구(README §배포 5)
- [ ] 실제 iPhone Safari로 한 번(W-51 보고서 사용자 확인 목록)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 계정 없이 되는 부분 (status in-progress)
- 한 일
  - `web/src/app/staleChunk.ts` `reloadOnStaleChunk(window)` — `vite:preloadError`면 `preventDefault` + `location.reload()` 한 번. sessionStorage `alab:stale-chunk-reload`에 시각을 적어 10초 안 재발은 새로고침하지 않고 오류를 그대로 둔다(무한 반복 방지). 저장소를 못 쓰면 새로고침 안 함. `client.tsx`에서 hydrate 전에 등록. 테스트 `staleChunk.test.ts`(한 번·10초 가드·다음 배포 때 다시·저장소 차단).
  - 배포 설정 점검: `wrangler.toml` name `augmentlab`·출력 `dist/client`, `SITE`·`robots.txt` Sitemap 일치. 로컬 `wrangler pages dev`로 확인 — HTML·robots·sitemap `max-age=0, must-revalidate`(Pages 기본), `/assets/*` 1년 immutable, `/img`·`/fonts` 1주, `/og` 1일, 404 `no-store`, `/ko/tierlist`→301, `/tierlist/`·`.html`→308 `/tierlist`. 바꿀 것 없음. dist 956파일·63MB(Pages 한도 2만 파일·파일당 25MiB 안).
  - 소유확인 메타: `VITE_*_SITE_VERIFICATION`을 넣고 빌드하면 `/`·`/en`에 google·naver·msvalidate.01 메타가 나오는 것 확인.
  - `package.json` `deploy` = `npm run build && wrangler pages deploy`(브랜치는 `-- --branch main`으로 준다).
  - `docs/migration/web/README.md` §배포 · 검색 등록을 절차서로 다시 씀(첫 배포·이름 선점 시 바꿀 파일·미리보기 확인 목록·업데이트·롤백·검색 4곳·IndexNow·스토어 문구 ko/en). 확정 사항 표 배포 줄의 "PR마다 미리보기 URL"(Git 연결 전용)을 Direct Upload로 고침.
  - 저장소 README 상단에 웹 배지, 소개·스택 줄에 웹 주소.
- **남은 일 = 사용자 로그인 후 배포·등록**: `wrangler login` → `pages project create` → `npm --prefix web run deploy -- --branch main` → 미리보기 확인 → 검색 4곳 소유확인 코드를 `web/.env.production`(다음은 `robots.txt`)에 넣어 재배포 → sitemap 제출 → 스토어 문구. 끝나면 체크리스트 1·3줄과 사용자 확인 줄을 `[x]`, status done.
- 주의점: Direct Upload 프로젝트는 나중에 Git 자동 빌드로 못 바꾼다. 이름이 선점돼 주소가 달라지면 README §배포 1의 파일 목록을 모두 바꾼다. 소유확인은 HTML 파일 방식 대신 메타 태그(Pages의 `.html` 308 리다이렉트).
- 승격 후보: 없음

### 2026-12-08 · 첫 배포
- 사용자가 Cloudflare 가입(이메일 가입이 "You are unable to sign up at this time"으로 막혔다가 다시 시도해 성공) → `wrangler login`.
- `pages project create augmentlab --production-branch main` — wrangler 4.171은 Pages 명령을 Workers로 넘기려다 실패한다("Missing entry-point"). 처음 한 번만 `--force`로 옛 Pages에 직접 만들었다. 이후 `pages deploy`는 `--force` 없이 Pages로 간다.
- 주소 **https://augmentlab.pages.dev** 그대로 확보(대안 이름 불필요, 바꿀 파일 없음).
- origin/dev `b26a2c3`(PR #275) 빌드 → `wrangler pages deploy --branch main` 954파일 업로드(배포 `8657d6a0`).
- 실제 주소 확인(curl·Playwright 헤드리스, 데스크톱 1440·iPhone 13): `/`·`/en`·`/home`·`/tierlist`·`/en/tierlist/aatrox`·`/augments`·`/draft/aram`·`/builds`·`/mypage` 200·콘솔 오류 없음, `/nope`·`/en/nope` 404 + 각 언어 404 화면, `/ko/tierlist` 301·`/tierlist/` 308 → `/tierlist`, HTML `max-age=0`·`/assets` immutable·`nosniff`, robots `Sitemap:`·sitemap 818 `<loc>`·canonical 모두 `augmentlab.pages.dev`.
- 남은 일(사용자): 검색 소유확인 코드·sitemap 제출·스토어 문구·실기기 Safari. 코드를 받으면 `web/.env.production`에 넣고 다시 배포.

### 2026-12-08 · Google 검색 등록
- 검색 등록은 **Google만** 하기로(사용자 결정) — README §4에서 네이버·Bing·다음·IndexNow 절차를 뺐다. `head.ts`의 naver·msvalidate 메타는 env가 없으면 안 나오므로 그대로 둔다.
- Search Console "URL 접두어" `https://augmentlab.pages.dev/` 추가 → HTML 태그 코드를 `web/.env.production`(`VITE_GOOGLE_SITE_VERIFICATION`)에 넣어 배포(`024644c9`) → `/` 소스에 `google-site-verification` 메타 확인 → **소유권 확인됨**(HTML 태그).
- Sitemaps에 `sitemap.xml` 제출 — 제출 직후 상태 "가져올 수 없음"(새 속성에서 흔한 일시 상태, 직접 받으면 200·`application/xml`·`<loc>` 818). 하루쯤 뒤 "성공"으로 바뀌는지 본다.
- URL 검사 `/` 색인 생성 요청 → "일일 할당량 초과"(새 속성 첫날 제한). **다음 날** `/`·`/en`·`/tierlist` 색인 요청을 다시 한다.
- 주의: `web/.env.production`이 없는 빌드를 배포하면 메타가 빠져 소유확인이 풀린다 — 파일은 커밋돼 있어야 한다.

