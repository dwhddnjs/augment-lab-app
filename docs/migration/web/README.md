# 웹 — 큰 틀과 웹에서 다른 점

앱(iOS·Android)과 **같은 기능**을 웹에 만들고, 웹 전용 랜딩·SEO 페이지를 더한다. 디자인은 앱 토큰을 그대로 써서 세 플랫폼이 한 제품으로 보이게 한다.
결정 배경·리서치 출처 전체: `docs/plans/2026-12-07-웹-구축-작업체계.md`

- **디자인 시안**: [증강연구소 웹 디자인](https://claude.ai/artifact/PoRcfpDwUzAcX4AHiVqUYZ) — 기준(토큰·컴포넌트) 1장, 데스크톱 1440 11장, 모바일 390 9장
- **값의 정답지**: `docs/migration/spec/*.md`. 시안과 spec·앱이 다르면 **앱이 이긴다**(시안은 배치 확인용, 이름·수치는 샘플)
- 진행 상황: `bash docs/migration/status.sh`

## 확정 사항

| 항목 | 결정 |
|---|---|
| 스택 | TanStack Start(React 19 + Vite 8) 정적 프리렌더 · TypeScript strict · CSS Modules + CSS 변수 토큰 · Vitest · Playwright · npm(`web/package.json` 하나) |
| 배포 | Cloudflare Pages(무료 대역폭 무제한, 상업 제한 없음). Direct Upload(`npm --prefix web run deploy`) — 절차는 아래 §배포 |
| 주소 | `augmentlab.pages.dev`(선점됐으면 `augment-lab`·`aramlab`). 나중에 도메인을 사면 301 이전 |
| 로케일 | `/` = ko, `/en` = en. 트레일링 슬래시 없음. `/ko/*` → `/:splat` 301 |
| 렌더 | 공개 페이지(랜딩·홈·티어리스트·챔피언·증강 도감)는 프리렌더·색인. 앱 화면(드래프트·빌드·마이페이지)은 `ssr:false`·noindex |
| 분석 | 이번 범위 밖(PostHog·Sentry는 출시 뒤 후보) |
| 저장 | 키·`.alab` 형식이 앱과 바이트 단위로 같다 → 파일로 앱 ↔ 웹 빌드 이동 |

## 웹에서 다른 점 (세션 규칙에 더하는 것)

`docs/migration/README.md` §세션 규칙을 그대로 따르고, 아래만 바꿔 읽는다.

- 브랜치·워크트리·시작·끝: 아래 **멀티 세션** 절을 따른다(1·3단계 대신).
- 명령: `npm --prefix web ci`(처음 한 번) → `npm --prefix web run build` · `npm --prefix web test` · `npm --prefix web run e2e`
- **W-00이 머지되기 전에는 다른 W 작업을 시작하지 않는다.** 의존성(npm 패키지)은 W-00에서만 추가한다. 필요하면 승격 후보로 적는다.
- 화면 이동은 `web/src/app/nav.ts`의 `useAppNav()`·`<AppLink>`만 쓴다. 다른 피처를 import하지 않는다(예외: `features/tierlist/top-tier` ← 홈·랜딩).
- 라우트 파일(`web/src/routes/**`, `routeTree.gen.ts`)은 W-00 뒤로 아무도 고치지 않는다. 피처는 `features/<x>/<X>Page.tsx`를 채운다.
- 색·간격·반경·타이포는 `design/tokens.css` 변수만 쓴다(W-01의 리터럴 검사 테스트가 막는다).
- 번역: 파일 상단 `L10n({ko, en})` → `L.t(locale)("키")`, 키 누락 시 en 폴백.
- W2·W3 작업은 끝날 때 dev 서버를 열어 자기 화면을 **데스크톱과 390 폭**으로 한 번 보고 진행 기록에 적는다(Herdr 옆 브라우저: `herdr-web-browser open <url> --show`, 폭은 `viewport iphone`·`pixel`, 오류는 `console`·`network` — 화면 크기를 바꾼 직후 첫 스크린샷은 겹쳐 나올 수 있어 다시 찍는다. 픽셀→pt 배율은 `스크린샷 폭 ÷ innerWidth`로 계산(dpr 3을 줘도 2배로 찍힌다). 확인이 끝나면 `viewport reset` + `reload` — 안 풀면 옆 패널이 계속 모바일 폭으로 보인다). 앱(시뮬레이터) 검증은 하지 않는다.

## 멀티 세션 — 병렬로 돌릴 때 (세션 규칙 1·3단계를 이것으로 바꿔 읽는다)

세션끼리 영향을 주지 않는 것이 첫째다. 사용자 확인을 기다리지 않고 머지하고 다음 작업으로 넘어간다.
**코디네이터 세션이 있으면**(보드의 `## 웹 W 작업` 공지) 머지와 작업 배정은 코디네이터가 한다. 워커는 4-3까지 하고 PR을 연 뒤 보드에 알린다. 코디네이터가 없으면 워커가 4-4부터 직접 한다.

**1. 시작 — 선점**
```bash
git fetch -q origin && git show origin/dev:docs/migration/status.sh | bash -s origin   # origin/dev 기준 상태(체크아웃을 안 건드림)
tail -20 "$(git rev-parse --git-common-dir)/migration-board.md"                         # 다른 세션이 잡은 것·공지
git worktree add .claude/worktrees/<ID> -b web/<ID> origin/dev                          # 브랜치 생성 = 선점. 이미 있으면 실패 → 다른 작업
cd .claude/worktrees/<ID> && npm --prefix web ci
```
- 고르는 기준: **시작가능**이고 보드에 선점 줄이 없는 것. 브랜치는 모든 워크트리가 공유하므로 만든 순간 다른 세션의 상태판에 **진행중**으로 보인다.
- 워크트리는 꼭 `origin/dev`에서 만든다. 로컬 `dev`는 사용자 메인 체크아웃의 브랜치라 뒤처져 있다.
- 선점하면 보드에 한 줄 적는다(아래 **3. 공유**).

**2. 작업 중 — 격리**
- 수정은 자기 워크트리 안의 `owns`·자기 작업 파일만(세션 규칙 그대로). 공용 파일이 필요하면 승격 후보.
- **사용자 메인 체크아웃**(저장소 루트)에서 브랜치 전환·pull·파일 생성을 하지 않는다. 모든 명령은 자기 워크트리 안에서.
- **포트는 워크트리마다 자동으로 다르다**(`web/aliases.ts`의 `ports`). dev 주소는 `npm --prefix web run dev` 출력에서 읽는다. e2e는 남의 서버를 재사용하지 않는다.
- 서버는 자기가 띄운 PID로만 끈다. `pkill -f vite`·`pkill wrangler`처럼 이름으로 끄지 않는다(다른 세션 서버가 죽는다).
- `git stash` 금지(모든 워크트리가 스택을 공유한다). 잠깐 치울 땐 WIP 커밋.
- herdr-web-browser 탭은 세션마다 따로다. 화면 확인이 끝나면 `viewport reset` + `reload`.

**3. 공유 — 보드**
- 게시판은 `.git/migration-board.md` 하나다(모든 워크트리가 같은 파일, `.claude/worktrees/BOARD.md`는 링크). **append만**, 한 줄 형식 `[MM-DD HH:MM] [세션] [ID] 내용`:
  ```bash
  echo "[$(date '+%m-%d %H:%M')] [<세션 이름>] [W-01] 선점" >> "$(git rev-parse --git-common-dir)/migration-board.md"
  ```
- 적을 때: 선점 · 다른 작업이 쓸 공개 API(export 이름·시그니처·CSS 변수 이름)를 확정했을 때 · 승격 후보를 적었을 때 · 머지했을 때(새로 시작가능해진 ID 포함) · 막혔을 때.
- 시작 전과 머지 전에 `tail -20`으로 읽는다. 다른 세션 작업의 내용은 머지된 뒤 그 작업 파일의 **진행 기록**에서 본다.

**4. 끝 — 체크리스트 기록·자동 머지**
1. `git fetch -q origin && git rebase origin/dev` — owns가 겹치지 않아 충돌이 없어야 한다. 충돌이 나면 멈추고 보드·사용자에게 알린다.
2. `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 모두 통과, `bash docs/migration/status.sh diff <ID>` → "owns 밖 변경 없음".
3. **작업 파일에 기록**: 체크리스트 `- [x]`(사용자 확인 항목은 `[ ]`로 둔다), `status: done`, 진행 기록(날짜 · 한 일 · 공개 API · 주의점 · 사용자가 볼 것). 커밋.
4. `git push -u origin web/<ID>` → `gh pr create --base dev` → `gh pr merge --merge`. `--delete-branch`는 쓰지 않는다(워크트리 안에서 브랜치를 바꾸려 한다).
5. 보드에 머지 한 줄(PR 번호, 새로 시작가능해진 ID). 정리: 저장소 루트로 가서 `git worktree remove .claude/worktrees/<ID> && git branch -D web/<ID> && git push -q origin --delete web/<ID>`.
6. 다음 시작가능 작업을 골라 1부터 다시(5시간 한도 95% 경고 전까지). 사용자 메인 체크아웃의 `dev`는 사용자가 직접 `git pull` 한다.

## 웹 적응 (이것만 앱과 다르고, 나머지는 spec 그대로)

- **레이아웃**: 회전이 없다. 데스크톱 드래프트 = 앱 가로 레이아웃. 폰 가로(`(orientation:landscape) and (max-height:500px)`) = 앱 가로 레이아웃 + 상단 바 숨김. 폰 세로 = 시안의 세로 배치. 레이아웃이 바뀌어도 상태는 페이지 루트에 둔다.
- **내비게이션**: 모바일(<768) = 떠 있는 캡슐 탭바 62·여백 21 + 원형 `+`. 데스크톱 = 상단 바(로고·메뉴·드래프트 시작). 모드 선택은 `+` 위 원 버튼 2개(모바일)·버튼 아래 팝오버(데스크톱).
- **입력**: 커스텀은 클릭 담기와 pointer 드래그(180ms 누름)를 항상 둘 다 → "빠른 모드" 토글 없음. 빌드 삭제 = 터치 500ms·`contextmenu`·보이는 삭제 버튼. 가장자리 스와이프 없음. `:hover`·`:focus-visible`, Esc로 서랍·오버레이 닫기. 칼바람은 1·2·3 키로 선택.
- **모바일 웹**: `viewport-fit=cover`, safe-area, `100dvh`, 드래그 핸들 `touch-action:none`, 키보드가 탭바를 밀지 않게.
- **빼는 것**: 햅틱, 이미지 프리웜·SetupScreen, 스플래시, 리뷰 요청, 빌드 상세 당겨서 확대.
- **확인창·서랍·시트**: `<dialog>` + CSS. `alert/confirm` 금지.
- **최신 네이티브 값을 따른다**(spec·RN과 다른 곳): 커스텀 증강 최대 **6**, `theme:v1` 기본 **dark**, 마이페이지 "개인정보처리방침" 행.
- **마이페이지 "앱 버전"**: `web · <커밋 해시>` + 그 아래 "앱 다운로드"(App Store·Play) 행.
- **저장**: 쓰기 전에 항상 다시 읽고, `storage` 이벤트가 오면 다시 불러온다(멀티탭).
- **hydration**: 테마는 `<head>` 인라인 스크립트가 먼저 `data-theme`를 정한다. 로케일은 경로가 이긴다(저장값으로 자동 리다이렉트 안 함). 데이터는 클라이언트 엔트리가 로케일 청크를 await한 뒤 hydrate.
- **폰트**: 시스템 스택(Apple SF + Apple SD Gothic Neo, Android Roboto + Noto). Windows·Linux만 Pretendard 폴백.
- **아이콘·에셋**: Android와 같은 MCI·MI 폰트·glyphmap, `res/drawable-nodpi/`(빌드 전에 `copy-assets`가 복사).

## 라우트

| 웹 경로 | 앱 | 렌더 |
|---|---|---|
| `/` | –(랜딩) | 프리렌더 |
| `/home` | 홈 탭 | 프리렌더 |
| `/tierlist`, `/tierlist/<champion>`(DDragon id 소문자, 모르면 404) | 티어리스트 탭·챔피언 모달 | 프리렌더 |
| `/augments`, `/augments/<id>` | –(증강 도감) | 프리렌더 |
| `/builds`, `/build?id=&saved=1` | 내 빌드·빌드 상세 | `ssr:false`, noindex |
| `/mypage`, `/mypage/data` | 마이페이지·데이터 관리 | `ssr:false`, noindex |
| 어느 페이지든 `?launch=mode\|aram\|custom&headliner=` | 모드·챔피언 선택 | 마운트 뒤 오버레이 |
| `/draft/aram?champion=&headliner=&seed=`, `/draft/items`(history state), `/draft/custom?champion=` | 드래프트 3화면 | `ssr:false`, noindex |

모든 경로 앞에 선택적 `{-$locale}`(`en`만 허용). 드래프트 사이 이동(launch → aram → items → build)은 전부 `replace`, 브라우저 뒤로가기는 `useBlocker` → 나가기 확인.

## 스텁 계약 (W-00이 만들고 각 소유자가 채운다)

| 스텁 | 채우는 작업 |
|---|---|
| `features/<x>/<X>Page.tsx`(라우트가 import) | 각 피처 |
| `features/{aram,custom,launch}/search.ts`(`launch`는 `__root`의 validateSearch가 씀) | W-25b · W-29d · W-23 |
| `features/launch/LaunchOverlay.tsx`(lazy) | W-23 |
| `features/tierlist/top-tier/TopTierSection.tsx` | W-30 |
| `features/aram/{reveal,drawer}` 진입 컴포넌트 | W-26 · W-27 |
| `seo/head.ts`(`headFor(routeId, ctx)`), `seo/prerender-pages.ts` | W-41 |
| `infra/settings/boot-script.ts` | W-03 |
| `app/nav.tsx`(`useAppNav`·`AppLink`·`useLocale`·`DraftItemsState`) — 동작하는 최소 구현 | W-06 |
| `app/NotFound.tsx`(404 화면, `/404` 경로가 `404.html`로 구워진다) | W-06 |
| `design/tokens.css`(바탕·글자·accent 최소값) | W-01 |
| `core/data/load.ts`(`loadGameData`·`gameData`, 로케일 청크 `bundle.{ko,en}.ts`) — 원본 JSON 그대로, 모델은 W-02a | W-02a |
| `core/data/locale.ts`(`Locale`·`toLocale`·`localeParam`), `infra/kv.ts` | W-00이 완성 |

시그니처를 바꿔야 하면 바꾸지 말고 승격 후보로 적는다.

**W-00이 확인한 것**: Vite 8.4·TanStack Start 1.170·React 19.3·TypeScript 7.0·Vitest 5·Playwright 1.65 조합으로 build·프리렌더·타입 검사·E2E가 통과한다(Vite 7 고정 불필요).
프리렌더는 `autoSubfolderIndex: false` → `/tierlist.html`. Cloudflare Pages가 `/tierlist/`·`/tierlist.html`을 `/tierlist`로 옮기고, 없는 주소엔 `404.html`을 404로 준다(E2E로 확인).
Start에 **사이트맵 생성이 내장**돼 있다(`tanstackStart({ sitemap: { enabled, host } })` + 페이지별 `sitemap.alternateRefs`) — W-41은 `gen-sitemap.ts`를 직접 쓰기 전에 이것부터 본다.

## 작업 표

owns는 저장소 루트 기준(`web/src/` 생략). 상태는 `status.sh`가 frontmatter로 계산한다.

| 웨이브 | 작업 |
|---|---|
| **W0 기반** | W-00 골격 · W-01 토큰(`design/`) · W-02a 데이터·텍스트(`core/data`·`core/text`) · W-02b 아이템·티어 계산(`core/items`·`core/tierlist`) · W-03 설정·번역(`core/settings`·`infra/settings`) · W-04 저장·백업(`core/storage`·`core/backup`·`infra/storage`) · W-05 이미지(`infra/images`·`ui/image`) · W-06 셸(`app/`) |
| **W1 공용 UI** | W-10 유리(`ui/surface`) · W-11 카드(`ui/cards`) · W-12a 헤드라이너 규칙(`core/headliners`) · W-12b 헤드라이너 UI(`ui/headliner`) · W-13 아이템 UI(`ui/items`) · W-14 빌드 카드(`ui/builds`) · W-15 소형 공용(`ui/common`) · W-16 챔피언 그리드(`ui/champions`) |
| **W2 피처** | W-20 홈 · W-21 내 빌드 · W-22 빌드 상세 · W-23 런치 · W-24 칼바람 엔진 · W-25a 카드 · W-25b 화면 · W-26 등장 연출 · W-27 서랍 · W-28 아이템 선택 · W-29a~d 커스텀(상태·픽·선택·조립) · W-30 티어리스트 목록 · W-31 챔피언 페이지 · W-32 마이페이지 · W-33 데이터 관리 |
| **W3 웹 전용** | W-40 랜딩 · W-41 SEO · W-42 증강 도감 |
| **W4 직렬** | W-50 통합·E2E · W-51 브라우저 검수·보고서 · W-52 배포·검색 등록 (이때는 다른 W 작업을 돌리지 않는다) |

**병렬 시작 순서** (동시 세션 2~3개 권장 — Pro 한도 공유)
1. W-00 머지 직후: W-01 · W-02a · W-03
2. 그다음: W-02b · W-04 · W-05 · W-10 · W-12a · W-24 · W-29a
3. 이후는 `status.sh`의 "시작가능"을 고른다. 세션마다 "W-xx 해줘".

## 테스트

- **단위(Vitest)**: `core/**`는 iOS·Android와 같은 골든 값(확률 ±3%p, 헤드라이너 13종 × 50판, 정렬 해시, `pct`·`jsToFixed`, computeStats, `.alab` 바이트, 로컬 날짜 파일명, parseBuilds 거부). 저장소 `data/` JSON을 직접 읽는다. `search.ts` 방어 파싱, 토큰 리터럴 검사.
- **dist 검사(`check-dist`)**: HTML 수 = 172×2 + 233×2 + 정적 페이지, 페이지마다 title·canonical·hreflang·`lang`, 앱 화면 noindex, sitemap 집합 = dist 집합.
- **E2E(Playwright)**: W-50 작업 파일 참고.
- **브라우저 검수·보고서**: W-51. 테스트한 범위와 사용자가 직접 볼 목록을 `docs/verification/<날짜>-web-parity.md`에 남긴다.

## 배포 · 검색 등록 (W-52)

Cloudflare Pages **Direct Upload**(내 컴퓨터에서 빌드 → `wrangler pages deploy`)로 올린다. 설정은 `web/wrangler.toml`(`name = "augmentlab"`, 출력 `dist/client`), 헤더 `web/public/_headers`, 리다이렉트 `web/public/_redirects`. 사이트 주소의 정답은 `web/src/seo/site.ts`의 `SITE` 하나다(canonical·hreflang·sitemap·OG가 모두 이 값).

> Direct Upload로 만든 프로젝트는 나중에 GitHub 자동 빌드로 바꿀 수 없다(바꾸려면 새 프로젝트). PR마다 미리보기 URL이 필요해지면 그때 Git 연결 프로젝트를 새로 만든다.

### 캐시 · 동작 (로컬 `wrangler pages dev`로 확인함)

| 경로 | Cache-Control | 비고 |
|---|---|---|
| HTML·`robots.txt`·`sitemap.xml` | `public, max-age=0, must-revalidate` (Pages 기본) | 배포하면 바로 새 HTML |
| `/assets/*` | `public, max-age=31536000, immutable` | 파일 이름에 해시 |
| `/img/*`·`/fonts/*` | 1주 | 이름 고정(Android 에셋 복사본) |
| `/og/*` | 1일 | |
| 404 | `no-store` | `404.html`·`en/404.html` |

- `/tierlist/`·`/tierlist.html` → `/tierlist` 308(Pages 기본), `/ko/*` → `/*` 301(`_redirects`).
- 배포 뒤 열려 있던 탭이 사라진 옛 청크를 부르면(`vite:preloadError`) 한 번만 새로고침한다(`web/src/app/staleChunk.ts`, 10초 안 재발은 그대로 오류).

### 1. 첫 배포 (사용자)

```bash
npx --prefix web wrangler login                                            # 브라우저로 Cloudflare 로그인
npx --prefix web wrangler pages project create augmentlab --production-branch main --force   # 처음 한 번만 --force(아래)
npm --prefix web ci
npm --prefix web run deploy -- --branch main                               # build → check-dist → 업로드(프로덕션)
```

- `project create`가 알려 주는 주소가 **`augmentlab.pages.dev`가 아니면**(이름이 이미 쓰여 `augmentlab-xxxx.pages.dev`처럼 붙으면) 프로젝트를 지우고(`npx --prefix web wrangler pages project delete augmentlab`) 대안 이름 `augment-lab` → `aramlab` 순으로 다시 만든다. 그 다음 아래를 새 주소로 바꾸고 커밋한 뒤 배포한다:
  `web/wrangler.toml`의 `name` · `web/src/seo/site.ts`의 `SITE` · `web/public/robots.txt`의 `Sitemap:` · `web/src/seo/head.test.ts`의 기대 주소 · 저장소 `README.md` 웹 링크 · 이 절.
- `--branch main`을 빼면 wrangler가 현재 git 브랜치 이름으로 올려 **미리보기**가 된다(`<브랜치>.augmentlab.pages.dev`). 정식 공개 전 확인용으로는 `npm --prefix web run deploy -- --branch preview`.
- wrangler 4.171부터 Pages 명령을 Workers로 넘기려다 "Missing entry-point"로 실패한다. 프로젝트를 만들 때만 `--force`로 옛 Pages에 직접 만들고, 그 뒤 `pages deploy`는 `--force` 없이 된다(2026-12-08 첫 배포에서 확인). 프로젝트는 이미 만들어져 있다.
- 커밋 안 된 변경이 있으면 경고가 나온다. 배포는 커밋된 상태에서 한다.

### 2. 미리보기 확인 목록

배포 출력의 주소(`https://<해시>.augmentlab.pages.dev`)와 `https://augmentlab.pages.dev`에서:

- [ ] `/`(랜딩)·`/en`·`/home`·`/tierlist`·`/tierlist/ahri`·`/augments`가 뜨고 이미지·폰트가 나온다
- [ ] `/draft/aram`에서 드래프트 한 판 → 빌드 저장 → `/builds`에 보인다(앱 화면은 클라이언트 렌더)
- [ ] `/ko/tierlist` → `/tierlist`, `/tierlist/` → `/tierlist`로 옮겨진다
- [ ] `/없는주소`·`/en/없는주소`가 각 언어 404 화면
- [ ] `/robots.txt`의 `Sitemap:`과 `/sitemap.xml`의 `<loc>`가 실제 주소와 같다
- [ ] 페이지 소스의 `<link rel="canonical">`이 실제 주소(`SITE`)와 같다
- [ ] (선택) `curl -sI https://augmentlab.pages.dev/assets/<아무 js>` → `immutable`, `curl -sI https://augmentlab.pages.dev/` → `max-age=0`

### 3. 이후 업데이트

`dev` → `main` 머지 후 `main`에서 `npm --prefix web run deploy -- --branch main`. 데이터 패치(`data/` 갱신)도 웹은 다시 배포해야 반영된다. 되돌리기는 Cloudflare 대시보드 → Pages → augmentlab → Deployments에서 이전 배포 "Rollback".

### 4. 검색 등록 (사용자)

소유 확인은 **메타 태그 방식**을 쓴다. 코드는 빌드 환경변수로 넣고, 랜딩(`/`·`/en`)에만 붙는다(`web/src/seo/head.ts`의 `verificationMeta`). 받은 코드를 `web/.env.production`에 적고 **커밋**한다(공개 HTML에 그대로 나가는 값이라 비밀이 아니다. `.env`·`.env*.local`은 gitignore라 쓰지 않는다):

```bash
# web/.env.production
VITE_GOOGLE_SITE_VERIFICATION=<구글 content 값>
VITE_NAVER_SITE_VERIFICATION=<네이버 content 값>
VITE_BING_SITE_VERIFICATION=<빙 msvalidate.01 content 값>
```

→ 다시 배포 → `/` 페이지 소스에 `<meta name="google-site-verification" …>` 등이 보이면 각 사이트에서 "확인".
HTML 파일 업로드 방식은 쓰지 않는다: Pages가 `/xxx.html`을 `/xxx`로 308 리다이렉트해 확인이 실패할 수 있다(꼭 써야 하면 받은 파일을 `web/public/`에 그대로 두고 배포).

| 서비스 | 등록 | 소유 확인 | sitemap |
|---|---|---|---|
| Google Search Console | "URL 접두어" 속성으로 `https://augmentlab.pages.dev/`(도메인 속성은 DNS가 필요해 pages.dev에서 불가) | HTML 태그 → `VITE_GOOGLE_SITE_VERIFICATION` | Sitemaps → `sitemap.xml` 제출 |
| 네이버 서치어드바이저 | 웹마스터 도구 → 사이트 등록 `https://augmentlab.pages.dev` | HTML 태그 → `VITE_NAVER_SITE_VERIFICATION` | 요청 → 사이트맵 제출 `https://augmentlab.pages.dev/sitemap.xml`. 검증 → robots.txt 수집 확인 |
| Bing Webmaster | Search Console에서 가져오기(가장 빠름) 또는 URL 직접 추가 | 가져오기면 불필요. 직접이면 HTML 메타 태그 → `VITE_BING_SITE_VERIFICATION` | Sitemaps → `https://augmentlab.pages.dev/sitemap.xml` |
| 다음 웹마스터도구 | `https://webmaster.daum.net` 사이트 등록 | **robots.txt 방식**: 발급된 `#DaumWebMasterTool:…` 한 줄을 `web/public/robots.txt` 맨 아래에 그대로 붙여 커밋·배포 | 별도 제출 없음(robots의 `Sitemap:`을 읽는다) |

- **robots 확인**: `https://augmentlab.pages.dev/robots.txt`가 `Allow: /`와 `Sitemap:` 줄을 보여야 한다. Search Console "robots.txt 보고서", 네이버 "검증 → robots.txt"에서 수집됐는지 본다. 앱 화면(드래프트·빌드·마이페이지)은 robots가 아니라 페이지 `noindex`로 뺀다 — robots에서 막으면 noindex를 못 읽으니 robots는 그대로 둔다.
- **IndexNow(Bing·네이버·Yandex 공용)**: 키(영숫자 8~128자)를 하나 만들고, 그 키를 내용으로 하는 `web/public/<키>.txt`를 커밋·배포한 뒤, 배포마다 바뀐 주소를 알린다:
  `curl "https://api.indexnow.org/indexnow?url=https://augmentlab.pages.dev/&key=<키>"` (여러 개는 같은 주소에 JSON `{"host","key","urlList":[…]}` POST). 첫 등록 땐 sitemap 제출로 충분하고, 데이터 패치 뒤 티어리스트 갱신을 빨리 알리고 싶을 때 쓴다.
- 등록 직후 Search Console "URL 검사"로 `/`·`/en`·`/tierlist` 색인 생성을 요청하면 첫 수집이 빨라진다.

### 5. 웹 링크 안내

- 저장소 `README.md` 상단에 웹 배지(`https://augmentlab.pages.dev`). 배포 뒤 링크가 열리는지 본다.
- 스토어 메타데이터 파일(fastlane 등)이 저장소에 없으므로, 스토어 설명엔 아래 문구를 사용자가 직접 넣는다:
  - App Store: **프로모션 텍스트**(심사 없이 언제든 수정)에 넣는다. 설명 본문은 새 버전 제출 때만 바뀐다.
  - Google Play: 자세한 설명 끝에 한 줄(변경은 심사·관리형 게시).

| 로케일 | 문구 |
|---|---|
| ko | 웹에서도 바로 써 보세요: https://augmentlab.pages.dev |
| en | Also available on the web: https://augmentlab.pages.dev/en |

SEO 기대치: "증강연구소"(브랜드)와 "〈챔피언〉 칼바람 증강"(롱테일)은 상위가 현실적이다. "칼바람"·"증강" 단독은 대형 사이트가 차지하고 있어 롱테일 페이지 수와 질로 승부한다.
