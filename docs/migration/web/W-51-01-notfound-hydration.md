---
id: W-51-01
title: 404 hydrate 불일치(React 오류 418) — /en/없는주소·없는 챔피언/증강
wave: W4
status: todo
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
- [ ] 원인 확정(비압축 빌드 또는 `vite build --minify false`로 #418 전체 메시지 확인)
- [ ] 위 표의 다섯 주소 모두 pageerror·console error 없음(라이트 테마 유지 포함)
- [ ] e2e: `e2e/smoke.spec.ts`에 `/en/nope`·`/tierlist/nope` 404 상태 + 오류 없음 추가

## 완료 기준
- [ ] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 배포 미리보기에서 `/en/nope`·`/tierlist/nope` — 404 화면, 콘솔 오류 없음

## 승격 후보

## 진행 기록
