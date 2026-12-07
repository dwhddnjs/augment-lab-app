---
id: W-51
title: 브라우저 직접 검수 + 보고서
wave: W4
status: done
depends: W-50
owns: (직렬)
spec: README §테스트
rn: —
app: I-41
---

# W-51 브라우저 직접 검수 + 보고서

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다.

## 목표
모든 화면을 직접 돌고 보고서를 쓴다.

## 체크리스트
- [x] Playwright 헤드리스(데스크톱 1440 Chromium·iPhone 15 WebKit·Pixel 7 Chromium·iPhone 가로 844×390 WebKit, 콘솔·네트워크)로 전 화면 — Safari는 WebKit으로 근사, 실기기·시뮬레이터 Safari는 보고서의 사용자 확인 목록으로
- [x] `docs/readme/*.png`·시안과 비교, 작은 결함은 바로 고침, 큰 결함은 W-51-0x로
- [x] 보고서 `docs/verification/<날짜>-web-parity.md` + Artifact — 테스트한 범위(흐름·뷰포트·브라우저 표)와 사용자가 직접 볼 목록

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 보고서의 "사용자가 직접 확인할 목록"

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
### 2026-12-07
- 한 일: 정적 빌드를 `wrangler pages dev`로 띄우고 Playwright 헤드리스로 4프로필 × ko·en × 라이트·다크 = 16조합, 20상태(랜딩~404, 드래프트 연출·리롤·서랍·아이템·커스텀 담기 포함)를 돌며 콘솔·네트워크를 모음. 가로 넘침 스캔(375·412·844×390·1024). 보고서 `docs/verification/2026-12-07-web-parity.md`.
- 수정 3건: ① 404 — `en/404.html` 프리렌더, `/{-$locale}` 레이아웃 `notFoundComponent`(문서째 다시 그려 data-theme 잃던 것), `AppLink`·`useAppNav`가 locale param을 `'en'|undefined`만(`/nope/home` 링크) ② 모바일 모드 선택 라벨을 앱처럼 원 안으로 ③ 데이터 관리 뒤로 버튼.
- 큰 결함: W-51-01(404 hydrate 불일치 React #418 — `/en/nope`·`/tierlist/nope`).
- 판단: 모바일 랜딩에 홈 링크 없음은 의도(시안 m-Landing과 같음).
- 주의점: 직렬 작업이라 owns 밖(`routes/{-$locale}/route.tsx`·`app/nav.tsx`·`seo/`·`features/launch`·`features/data-manage`)을 직접 고쳤다. 라우트 파일 한 줄(notFoundComponent)은 W-00 고정 규칙 예외 — 코디네이터 확인 필요.
- W-52 메모: WebKit `Unable to preload CSS`는 재현 안 함 → `vite:preloadError` 처리 권장.
- 사용자가 볼 것: 보고서의 "사용자가 직접 확인할 목록"(실기기 Safari 등).
