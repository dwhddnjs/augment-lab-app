# 웹 전 화면 검수 (W-51) — 2026-12-07

**Verdict: PASS (결함 3건 수정, 큰 결함 1건 W-51-01로 넘김)**

## 방법
- 대상: `web/` 정적 빌드(`npm run build` → `dist/client`)를 `wrangler pages dev`(Cloudflare Pages와 같은 규칙)로 띄움. origin/dev `520f418`(W-50 머지) 기준.
- 도구: 설치된 Playwright로 헤드리스 스크립트(저장소 밖). 시뮬레이터·herdr 브라우저는 쓰지 않음(사용자 규칙).
- 시드: `builds:v1`에 아리 칼바람 빌드 1개, `theme:v1`은 조합마다 light/dark.
- 이미지 CDN(DDragon·CDragon)은 스텁 없이 실제로 받음 — 실패 요청을 보기 위해.
- 각 화면에서 `pageerror`·`console.error/warning`·`requestfailed`(이동 중 취소 `ERR_ABORTED` 제외)·HTTP 4xx/5xx를 모음.
- 화면당 스크린샷을 찍어 `docs/readme/*.png`(앱 캡처), 시안 "증강연구소 웹 디자인"(d-·m- 파일 소스), 앱 구현(`native/ios`)과 비교. 시안과 앱이 다르면 앱 기준.
- Safari는 WebKit 프로필로 근사. **실기기·시뮬레이터 Safari는 아래 "사용자가 직접 확인할 목록"으로 넘긴다.**

## 테스트한 범위

프로필: **D** = Chromium 1440×900 · **i** = WebKit iPhone 15(393×659) · **P** = Chromium Pixel 7(412×839) · **L** = WebKit iPhone 가로 844×390.
조합: 프로필마다 ko·en × 라이트·다크 = 4조합(총 16조합 × 20상태 = 스크린샷 320장).

| 화면 / 상태 | 주소 | D | i | P | L | 결과 |
|---|---|---|---|---|---|---|
| 랜딩 | `/` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 홈 | `/home` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 내 빌드 | `/builds` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 빌드 상세 | `/build?id=` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 모드 선택 | `?launch=mode` | ✓ | ✓ | ✓ | ✓ | **수정**(아래 2) |
| 챔피언 선택 | `?launch=aram` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 칼바람 — 헤드라이너 연출 | `/draft/aram?…&headliner=bees&seed=42` | ✓ | ✓ | ✓ | ✓ | 오류 없음, 무대 탭으로 넘김 |
| 칼바람 — 카드·리롤 | 〃 | ✓ | ✓ | ✓ | ✓ | 리롤 후 그 슬롯 버튼 비활성 |
| 칼바람 — 픽 서랍 | 〃 | ✓ | ✓ | ✓ | ✓ | 증강 n/6(앱 PickedDrawer와 같음), Esc로 닫힘 |
| 칼바람 — 끝까지 → 아이템 | `/draft/items` | ✓ | ✓ | ✓ | ✓ | 4라운드 후 이동, 아이템 2개 선택 |
| 커스텀 — 증강 2개 담기 | `/draft/custom?champion=Garen` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 티어리스트 목록 | `/tierlist` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 티어리스트 챔피언 | `/tierlist/ahri` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 증강 도감 목록 | `/augments` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 증강 상세 | `/augments/big-brain` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 마이페이지 | `/mypage` | ✓ | ✓ | ✓ | ✓ | 오류 없음 |
| 데이터 관리 | `/mypage/data` | ✓ | ✓ | ✓ | ✓ | **수정**(아래 3) |
| 404 | `/no-such-page`, `/en/no-such-page` | ✓ | ✓ | ✓ | ✓ | **수정 + W-51-01**(아래 1) |

추가 검사
- 가로 넘침(`scrollWidth > innerWidth`): iPhone SE(375, WebKit)·Pixel 7·844×390·1024×768에서 위 13개 주소 × ko·en — **넘침 없음**.
- 수정 뒤 재확인: D·i·L × 라이트·다크로 404(ko·en)·모드 선택(ko·en)·데이터 관리 뒤로 버튼(→ `/mypage`).

## 발견·수정한 결함

1. **404 — en 사용자가 다크 404·한국어 링크를 봄** (수정, 일부 W-51-01)
   - `/en/없는주소`에 ko `404.html`이 나가고 en으로 hydrate 되며 React #418 → 문서(`<html>`)째 다시 그려 `data-theme`가 사라짐(라이트 사용자에게 다크 404).
   - `/nope`처럼 첫 조각이 locale param으로 잡히면 404의 "메인으로" 링크가 `/nope/home`(다시 404)이 됨.
   - 고침: `en/404.html`도 굽기(`seo/prerender-pages.ts`, Pages는 가장 가까운 404.html을 내준다), `/{-$locale}` 레이아웃에 `notFoundComponent`(문서 유지), `AppLink`·`useAppNav`가 locale param을 `'en' | undefined`로만 넘기게(`app/nav.tsx`).
   - 남은 것: `/en/nope`·`/tierlist/nope` 같은 주소는 여전히 #418(화면·테마는 맞음) → **W-51-01**.
2. **모바일 모드 선택 라벨이 원 밖에 있어 뒤 글자와 겹침** (수정)
   - 앱 `ModeSelectOverlay`는 아이콘 24 + caption 라벨이 원 60 안(다크 민트). 웹은 라벨이 원 아래 흰 글자라 "티어리스트 ›"·헤드라이너 이름과 겹쳤다(특히 가로 844×390).
   - 고침: 원 안에 라벨(`circleName`), 원 밖 이름·설명은 데스크톱 팝오버에서만(`features/launch`). 포커스 링은 원에만.
3. **데이터 관리에 뒤로 버튼 없음** (수정)
   - 앱(`docs/readme/data-manage.png`)은 내비게이션 바 왼쪽에 뒤로 원 버튼. 웹은 제목만.
   - 고침: 왼쪽 `GlassButton chevron.left` → `nav.back('/mypage')`(`features/data-manage`).

### 고치지 않은 관찰(의도 또는 앱과 같음)
- **모바일 랜딩에 홈 링크 없음** — 의도로 판단. 시안 m-Landing도 머리에 로고·EN·"시작"(→ 모드 선택)만 있고, "칼바람 티어리스트"로 들어가면 탭바(메인)가 있다. 데스크톱은 상단 바가 전 화면 공용이라 "메인"이 있다.
- 홈 헤드라이너 패널·증강 카드·칼바람 카드는 라이트 테마에서도 어둡다 — 앱과 같다(무대·카드 프레임은 두 모드 공통).
- 데스크톱 커스텀은 카드 3열이 시안(228px)보다 크다(약 260px) — 앱 가로 배치 계산을 따른 것, 배치는 시안과 같다.
- 픽 서랍 "증강 1/6"(칼바람 4라운드인데 6) — 앱 `PickedDrawer.slots = 6`과 같다.
- 커스텀 en 희귀도 칩 "Prism"(도감은 "Prismatic") — 앱 `AugmentPickGrid`와 같다.
- 마이페이지 "앱 버전 web · dev" — 로컬 빌드라서. 배포 빌드 값은 W-52에서 확인.
- 콘솔 경고·실패 요청: 404 문서 자체의 404 응답 외에 **없음**(CDN 이미지 실패 0).
- 404 `<title>`이 en에서도 "404 — 증강 연구소"(라우트 head가 로케일을 안 받음) — W-51-01에서 같이 보면 된다.

## W-52(배포) 메모
- W-50이 본 WebKit `Unable to preload CSS`(상세로 막 옮긴 직후 뒤로)는 이번 헤드리스 돌기에서는 재현하지 않았다(빠른 뒤로가기 시나리오는 돌지 않음). 배포 뒤 옛 청크가 사라질 때와 같은 계열이라 `vite:preloadError` → 새로고침 처리를 W-52에서 넣을 것.

## 새로 만든 작업
- `docs/migration/web/W-51-01-notfound-hydration.md` — 404 hydrate 불일치(React #418), status: todo.

## 사용자가 직접 확인할 목록
- [ ] 실기기(또는 시뮬레이터) **iOS Safari**: 탭바·모드 선택 원·상단 바의 유리(`backdrop-filter`) 질감, 안전 영역(노치·홈 인디케이터) 여백
- [ ] iOS Safari: 칼바람 헤드라이너 연출(2.6초)·카드 flip·리롤 fade의 끊김 여부
- [ ] iOS Safari 가로 회전: 드래프트 중 세로↔가로 전환 시 판 유지·배치 전환
- [ ] iOS Safari: 스크롤 중 탭바 숨김/재등장(W-50 300ms 지연), 주소창 접힘과 겹침
- [ ] iOS Safari: 백업 다운로드(.alab)·복원 파일 선택이 실제로 되는지
- [ ] Android Chrome 실기기: 같은 흐름 한 번(+ → 칼바람 → 아이템 → 저장 → 상세)
- [ ] 모바일 모드 선택 원 안 라벨(수정 2) — 앱과 나란히 놓고 크기·색
- [ ] 데이터 관리 뒤로 버튼(수정 3) 위치가 앱 내비게이션 바와 맞는지
- [ ] 라이트 테마에서 `/en/아무거나` 404가 라이트로 나오는지(수정 1)
