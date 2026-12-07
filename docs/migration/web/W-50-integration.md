---
id: W-50
title: 흐름 통합 + E2E
wave: W4
status: done
depends: W-06, W-20, W-21, W-22, W-23, W-25b, W-28, W-29d, W-30, W-31, W-32, W-33, W-40, W-41, W-42
owns: (직렬)
spec: README §테스트
rn: —
app: I-40
---

# W-50 흐름 통합 + E2E

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다.

## 목표
화면을 잇고 Playwright E2E를 쓴다. 이때는 다른 W 작업을 돌리지 않는다.

## 체크리스트
- [x] 프로필: 데스크톱 Chromium·iPhone WebKit·Pixel Chromium·iPhone 가로 844×390
- [x] `pageerror`·console error면 실패(hydration 포함)
- [x] 흐름: 랜딩 → 홈 → + → 칼바람(`?seed`) → 아이템 → 저장 → 상세 → 내 빌드
- [x] 커스텀 담기·저장, 티어리스트 검색 → 챔피언, 언어·테마, 백업 왕복
- [x] 히스토리: 드래프트 중 뒤로·새로고침, 저장 후 뒤로, state 없는 `/draft/items`
- [x] 실패 주입: QuotaExceeded 롤백·알림, 두 탭 동시 저장

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음(직렬 작업이라 필요한 곳을 직접 고쳤다 — 진행 기록 "고친 파일")

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 흐름 통합 + E2E 완료
**한 일** — `web/e2e/`에 Playwright 흐름 테스트. 전체 90개 통과(건너뜀 18), 한 번 약 38초, `--repeat-each=3` 270개 모두 통과(불안정 0).
- `playwright.config.ts`: 프로필 4개 — desktop(Chromium 1280×720)·iphone(WebKit iPhone 15)·pixel(Chromium Pixel 7)·iphone-landscape(WebKit, 뷰포트 844×390로 덮어씀 — 프리셋은 734×343).
- `e2e/fixtures.ts`(새 파일): 모든 테스트가 쓰는 `test`. 자동 픽스처가 같은 context의 모든 page에 `pageerror`·console error(hydration 경고 포함)를 모아 끝에 `[]`가 아니면 실패. 게임 이미지 CDN(`IMAGE_ORIGINS`)은 1×1 PNG로 대답(네트워크 무관·빠름). 헬퍼 `savedBuilds`·`seedBuilds`·`playAramToItems`(등장 연출 클릭 → 라운드마다 첫 카드 → `/draft/items`).
- `smoke.spec.ts`: 자체 `watchErrors`를 지우고 픽스처로. 404 테스트는 문서 자체 404 콘솔 줄만 허용.
- `flows.spec.ts`: ① 랜딩 → 홈 → +/드래프트 시작 → 칼바람 → 아리 ✓ → (`?headliner=bees&seed=42`로 다시 열어 결정적으로) 4라운드 → 아이템 2개 → 저장 → 상세(`?saved=1`) → 뒤로 = 홈 → 전체 보기 → 내 빌드 ② 커스텀(+ → 커스텀 → 가렌 → 증강 2·아이템 1 → 저장, `mode:'aram', custom:true`) ③ 티어리스트 초성 `ㅇㄹ` → `/tierlist/ahri` ④ 마이페이지 테마·언어(저장값·새로고침 유지·경로가 이김·상단 바 EN) ⑤ 백업 왕복(다운로드 파일명 → 초기화 → 같은 파일 복원, 파일의 `locale:v1=en`이면 `/en/mypage/data`로 옮김 — W-33 결정 확인).
- `history.spec.ts`: 드래프트 중 브라우저 뒤로 → 확인(계속 = 그대로, 종료 = 홈), Esc도 같은 확인(데스크톱) · 새로고침 = beforeunload 확인 → 같은 seed면 같은 카드 · 저장 뒤 브라우저 뒤로 = 홈(확인창 없음) · state 없는 `/draft/items` = 0/6·저장 비활성 → 나가기 확인 → 홈.
- `failure.spec.ts`: `Storage.prototype.setItem`이 `builds:v1`에만 `QuotaExceededError`를 던지게 해서 — 홈 삭제(카드 남고 토스트) · 상세 삭제(머무르고 토스트) · 아이템 저장(토스트, 머무름, 되돌린 뒤 다시 저장하면 정확히 +1) · 커스텀 저장(확인창, 담은 것 유지). 두 탭: 옛 목록을 든 두 탭이 차례로 저장 → 셋 다 남고, 열려 있던 내 빌드 탭이 storage 이벤트로 3개를 보인다.

**프로필 고른 기준** — 목표 3분보다 훨씬 빨라 핵심은 넓게 돌린다.
- 4개 프로필 모두: 스모크, 칼바람 저장 흐름, 커스텀, 티어리스트 검색, 히스토리 4개, 홈 삭제 실패(터치는 contextmenu = 길게 누르기 경로). 배치·입력(터치·WebKit)이 갈리는 흐름들.
- 데스크톱만: 테마·언어, 백업 왕복, 상세·아이템·커스텀 저장 실패, 두 탭. 저장소·설정 로직이라 배치와 무관하고, 파일 다운로드·여러 탭은 브라우저 차이를 보려는 테스트가 아니다.

**고친 파일(직렬 예외)과 이유**
- `features/build-detail/BuildDetailPage.tsx` — **버그**: 상세에서 삭제가 쓰기 실패하면 조용히 멈췄다(홈·내 빌드의 `ConfirmDeleteBuild`는 토스트). 같은 문구 `deleteFailed`("빌드를 삭제하지 못했어요")로 토스트. iOS는 둘 다 `try?`로 조용하지만 웹은 이미 알리기로 정해 둔 쪽에 맞췄다.
- `app/shell.module.css` — **버그**: 터치 기기에서 입력 중 탭바를 `display:none`으로 숨기는데, 검색 결과를 누르면 blur와 동시에 탭바가 되살아나 같은 탭의 pointerup/click이 탭바로 떨어졌다(폰 가로 844×390에서 아래쪽 결과를 누르면 이동 안 함, 8번 중 3번 — `tap()`으로도 재현). 숨김을 `visibility:hidden`으로 바꾸고 다시 보이는 것만 300ms 늦췄다. 모양·배치는 그대로.
- `web/e2e/*`, `web/playwright.config.ts` — 테스트.

**주의점**
- 두 탭이 **같은 몇 ms 안에** 저장하면(Promise.all 클릭) 하나를 잃는다 — localStorage에 탭 간 트랜잭션이 없어서다(Chromium은 렌더러마다 캐시를 비동기로 맞춘다). 사람이 그렇게 누를 수 없어 막지 않았다(`failure.spec.ts`에 `ponytail:`). 필요해지면 `navigator.locks` + 비동기 저장.
- 문서를 새로 연 기록(`page.goto`)끼리의 뒤로는 라우터가 막을 수 없다(beforeunload만) — 히스토리 테스트는 홈에서 앱 안 이동으로 드래프트에 들어간다.
- WebKit은 상세로 막 옮긴 직후(청크 CSS를 미리 받는 중) 곧바로 뒤로 가면 `Unable to preload CSS` 콘솔 오류를 남긴다(이동이 그 요청을 끊어서). 테스트는 상세가 그려진 뒤 뒤로 간다. 배포 뒤 옛 청크가 사라질 때도 같은 오류가 나므로 W-52가 `vite:preloadError` → 새로고침을 검토할 것.
- 랜딩(모바일)에는 홈으로 가는 링크가 없다(데스크톱은 상단 바 "메인"). 테스트는 "칼바람 티어리스트" CTA → 탭바 "메인"으로 간다. 의도인지 W-51이 볼 것.
- 칼바람 흐름은 `+`로 시작한 판(무작위)을 띄운 뒤 `?headliner=bees&seed=42`로 다시 연다 — 런치 시트는 seed를 넘기지 않는다(앱과 같음).

**사용자가 볼 것** — 없음(E2E). 브라우저 눈 검수는 W-51.

