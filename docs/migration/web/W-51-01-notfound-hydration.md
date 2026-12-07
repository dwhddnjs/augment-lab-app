---
id: W-51-01
title: 404 hydrate 불일치(React 오류 418) — /en/없는주소·없는 챔피언/증강
wave: W4
status: done
depends: W-51
owns: web/src/routes/__root.tsx, web/src/routes/{-$locale}/route.tsx, web/src/routes/{-$locale}/404.tsx, web/src/app/NotFound.tsx, web/src/app/AppShell.tsx, web/src/seo/prerender-pages.ts
spec: README §라우트, W-51 보고서(docs/verification/2026-12-07-web-parity.md)
rn: —
app: —
---

# W-51-01 404 hydrate 불일치

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다.

## 목표
Cloudflare Pages가 없는 주소에 내주는 404.html과, 그 주소로 hydrate 한 클라이언트 렌더가 같아서 콘솔 오류가 없게 한다.

## 지금 상태 (W-51에서 확인, `wrangler pages dev` + Playwright)
| 주소 | 내주는 파일 | 결과 |
|---|---|---|
| `/nope` | `404.html` | 오류 없음 |
| `/en/nope` | `en/404.html`(W-51에서 굽기 시작) | `Minified React error #418`(args HTML). 화면·data-theme는 맞다 |
| `/tierlist/nope`, `/en/tierlist/nope`, `/en/augments/nope` | `404.html`·`en/404.html` | 같은 #418 — 클라이언트는 챔피언/증강 라우트 안 notFound(셸 있음), 서버 HTML은 bare 404 |

- W-51이 이미 고친 것: `en/404.html` 프리렌더, `/{-$locale}` 레이아웃 `notFoundComponent`(이전엔 문서째 다시 그려 `data-theme`가 사라져 라이트 사용자가 다크 404를 봤다), 잘못된 locale param으로 생기던 `/nope/home` 링크.
- 남은 원인 후보: 404.html에 박힌 라우터 상태(`$_TSR`, /404 매치)와 클라이언트가 실제 주소로 고른 매치·head(`<title>`)가 다르다. 404 화면을 셸 밖(bare)으로 통일하거나, 404.html일 때 hydrate 대신 클라이언트 렌더로 시작하는 방법을 본다.

## 체크리스트
- [x] 원인 확정(비압축 빌드 또는 `vite build --minify false`로 #418 전체 메시지 확인)
- [x] 위 표의 다섯 주소 모두 pageerror·console error 없음(라이트 테마 유지 포함)
- [x] e2e: `e2e/smoke.spec.ts`에 `/en/nope`·`/tierlist/nope` 404 상태 + 오류 없음 추가

## 완료 기준
- [x] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 배포 미리보기에서 `/en/nope`·`/tierlist/nope` — 404 화면, 콘솔 오류 없음

## 승격 후보
- (반영함, owns 밖) `routes/{-$locale}/tierlist/$champion.tsx`·`routes/{-$locale}/augments/$id.tsx`에 `beforeLoad` notFound 3줄씩 — 렌더 중 throw를 라우트로 올리는 것 말고는 콘솔 오류를 없앨 길이 없다. `e2e/smoke.spec.ts` 404 테스트는 체크리스트 요구.

## 진행 기록
### 2026-12-07
- **원인**(비압축 빌드 + `wrangler pages dev` + Playwright, 고치기 전 7주소 × 다크·라이트):
  1. `/en/nope` — 전역 notFound가 로케일 레이아웃 `_notFound`로 잡혀 AppShell(상단 바·탭바) 안 Outlet에 404를 그렸다. 404.html은 `/404`라 셸 없음(bare) → #418.
  2. `/tierlist/nope`·`/augments/nope`(ko·en) — 피처가 **렌더 중** `throw notFound()` → React가 잡힌 오류를 `console.error({isNotFound…})`로 남기고, 라우트 head(챔피언/증강 기본 title "증강연구소")가 404.html의 `<title>`과 달라 #418.
  3. 404 `<title>`이 en에서도 한국어(`/404` head가 로케일을 안 받음).
- **고침**:
  - `app/NotFound.tsx`: `notFoundHead(locale)`(title ko "404 — 증강 연구소"/en "404 — Augment Lab" + robots noindex) export. `/404` 라우트와 레이아웃이 같이 쓴다.
  - `{-$locale}/route.tsx`: `head` — 매치가 notFound(`status === 'notFound' || _notFound`)면 `notFoundHead`.
  - `app/AppShell.tsx`: 레이아웃 매치가 `_notFound`(없는 주소)면 `bare`(셸 없이 Outlet).
  - `tierlist/$champion.tsx`·`augments/$id.tsx`: `beforeLoad`에서 없는 slug/id면 `throw notFound()`(렌더 전). 레이아웃 `notFoundComponent`가 받아 셸 없이 그린다. 피처 안 `throw notFound()`는 그대로(이제 닿지 않는 안전망).
- **확인**: 7주소(`/nope`, `/en/nope`, `/fr/tierlist`, `/tierlist/nope`, `/en/tierlist/nope`, `/augments/nope`, `/en/augments/nope`) × 다크·라이트 — pageerror 0, console error는 문서 자체 404 응답 줄뿐, `data-theme` 유지, title 로케일 맞음, 셸 없음, "메인으로" 링크 `/home`·`/en/home`.
- **e2e**: `smoke.spec.ts` 404 테스트를 7주소 + 라이트 테마 + title 검사로 넓힘. typecheck·test(287)·build·e2e(90 통과/18 skip) 통과.
- 공개 API: `notFoundHead(locale)`(app/NotFound.tsx).
- 주의점: `_notFound`는 TanStack 매치의 내부 필드(타입엔 있음, 1.171). 라우터 올릴 때 이 필드가 바뀌면 smoke 404 테스트가 잡는다.
- 사용자가 볼 것: 배포 미리보기에서 `/en/nope`·`/tierlist/nope` — 셸 없는 404, 콘솔 오류 없음, 라이트 유지.
