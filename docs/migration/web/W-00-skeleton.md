---
id: W-00
title: 골격 — TanStack Start·라우트·스텁·도구
wave: W0
status: done
depends: 
owns: web/, docs/migration/web/, docs/migration/README.md, docs/plans/2026-12-07-웹-구축-작업체계.md, docs/migration/status.sh, .claude/hooks/usage-guard.sh, .agents/skills/augment-check/, .gitignore, CLAUDE.md, README.md
spec: app-shell.md §1·§2·§3, design-system.md §6
rn: —
app: I-00, I-06a
---

# W-00 골격 — TanStack Start·라우트·스텁·도구

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
웹 앱의 뼈대를 세운다. 이 작업이 머지되기 전에는 다른 W 작업을 시작하지 않는다. 의존성은 여기서만 추가한다.

## 체크리스트
- [x] `web/package.json`(npm) — TanStack Start·React 19·Vite 8·TS strict, Vitest·Playwright. Vite 8 + prerender가 깨지면 Vite 7로 고정(→ 깨지지 않음, Vite 8.4 유지)
- [x] `vite.config.ts` — 정적 프리렌더(트레일링 슬래시 없음, `seo/prerender-pages` 목록 + crawlLinks), `@data` → 저장소 `data/` alias
- [x] `scripts/copy-assets.ts` — Android `drawable-nodpi`·아이콘 폰트·glyphmap → `public/`(gitignore)
- [x] 라우트 파일 전부(`{-$locale}` 선택 경로, `en`만 허용) + `routeTree.gen.ts` 커밋. 이후 라우트 파일은 아무도 고치지 않는다
- [x] `__root` — `html lang`, 테마 부트 스크립트 자리, notFound, `?launch` 오버레이 자리(lazy)
- [x] 클라이언트 엔트리 — 경로 로케일의 데이터 청크를 await한 뒤 hydrate
- [x] `infra/kv.ts` 완성 — localStorage 안전 래퍼(접근 실패·QuotaExceeded를 삼키지 않고 결과로 돌려준다)
- [x] 스텁 계약 전부 생성(README §스텁 계약). 스텁은 빈 화면이 아니라 화면 이름을 보여 준다
- [x] `wrangler.toml`(Pages), `public/_redirects`에 `/ko/* → /:splat 301` 자리
- [x] `docs/migration/status.sh` — `web/[W]-*.md`, `web/*` 브랜치, `web/src/routeTree.gen.ts` 제외
- [x] `.claude/hooks/usage-guard.sh` — 브랜치 이름 일반화(`native/<ID>`·`web/<ID>`)
- [x] `CLAUDE.md`·`README.md` 웹 섹션, `.gitignore`, `augment-check` 스킬에 `npm --prefix web test` 추가
- [x] 스모크: `npm --prefix web ci && npm --prefix web run build && npm --prefix web test && npm --prefix web run e2e`
- [x] dist에 `/`·`/en`·`/tierlist` HTML 존재, `wrangler pages dev`로 슬래시·`_redirects` 확인

## 완료 기준
- [x] 위 스모크 명령 통과
- [x] `bash docs/migration/status.sh diff W-00` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] `npm --prefix web run dev`로 열면 모든 라우트가 스텁 이름을 보여 준다
- [ ] `bash docs/migration/status.sh`에 W-01·W-02a·W-03이 시작가능으로 보인다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 완료
- **한 일**
  - `web/` 골격: TanStack Start 1.170 · React 19.3 · Vite 8.4 · TypeScript 7.0 · Vitest 5 · Playwright 1.65 · wrangler 4. npm 11의 `allowScripts`로 esbuild·workerd 설치 스크립트만 허용.
  - 라우트 16개(`{-$locale}` 레이아웃이 `en` 외 접두어를 404로, 렌더 전에 로케일 데이터 로드) + `routeTree.gen.ts` 커밋. `/404` 경로는 `404.html`을 굽기 위한 것.
  - 프리렌더 23쪽(정적 11 × 2 로케일 + 404). `autoSubfolderIndex: false`로 트레일링 슬래시 없는 파일 이름.
  - 클라이언트 엔트리 `src/client.tsx`가 경로 로케일 청크를 await한 뒤 hydrate.
  - `infra/kv.ts` 완성(실패를 결과로 돌려줌, `storage` 이벤트 구독), 스텁 전부, `app/nav.tsx` 최소 구현.
  - status.sh·usage-guard.sh·CLAUDE.md·README·augment-check 스킬·.gitignore 갱신.
- **검사**: `tsc --noEmit` 0 오류, Vitest 5파일 10개 통과, `vite build` + 프리렌더 통과, Playwright 52개 통과(데스크톱·iPhone·Pixel·iPhone 가로 × 13: 열림·lang·data-theme·콘솔 오류 0, 슬래시·`/ko` 리다이렉트, 404, `?launch=` 오버레이, 라이트 테마 부트).
- **하지 않은 것**: Chrome 수동 확인은 건너뜀 — 화면이 스텁 이름뿐이고 같은 내용을 Playwright가 Chromium·WebKit에서 봤다. 브라우저 직접 검수는 W-51.
- **주의점**
  - 라우트 파일·`__root`는 고정. 피처는 `features/<x>/<X>Page.tsx`만 채운다.
  - 데이터를 렌더 중에 읽으려면 `gameData(locale)`(동기). 새 로케일로 이동할 때는 `{-$locale}` beforeLoad가 받아 둔다.
  - E2E는 `npm run build` 뒤에 돈다(`npm run preview` = `wrangler pages dev dist/client`).
