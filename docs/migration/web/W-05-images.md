---
id: W-05
title: GameImage — 폴백·lazy·페이드
wave: W0
status: done
depends: W-02a
owns: web/src/infra/images/, web/src/ui/image/
spec: data.md §3, design-system.md §2.8
rn: src/components/ui/game-image.tsx
app: I-05
---

# W-05 GameImage — 폴백·lazy·페이드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
게임 이미지를 한 컴포넌트로 통일한다.

## 체크리스트
- [x] 폴백 체인(URL 목록 순서대로)
- [x] `loading=lazy`·`decoding=async`·width/height 필수(CLS 0)
- [x] placeholder `surface.raised`, 200ms 페이드
- [x] CDN preconnect 링크 내보내기(`__root`가 쓴다)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-05` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `routes/__root.tsx`(W-00 고정): `head().links`에 `...imagePreconnectLinks`(`infra/images/preconnect.ts`)를 펼쳐 넣기 — 코디네이터가 직렬로.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · W-05 세션
- 한 일: `ui/image/GameImage.tsx`(GameImage·AugmentImage), `infra/images/preconnect.ts`, 테스트 2개(SSR 렌더 속성, cdn.ts 호스트 ⊂ preconnect 목록).
- 공개 API
  - `<GameImage src={url | url[]} width height alt? fit?="cover"|"contain" fallback? bare? priority? className? style?>`
    - src 목록을 앞에서부터 시도, 다 실패하면 `fallback`(상자 가운데). 체인이 바뀌면 처음부터 다시(key 초기화).
    - `loading=lazy`·`decoding=async`, img width/height + 바깥 상자 px 크기·`aspect-ratio`(CLS 0). 반응형은 `style={{ width: '100%', height: 'auto' }}`.
    - 기본: 배경 `var(--surface-raised)`, opacity 0→1 200ms. `bare`: 투명·전환 0(증강 아이콘).
    - `priority`: 첫 화면 큰 이미지(LCP) — eager + `fetchpriority=high`.
    - 바깥 상자 `overflow:hidden` — 모서리는 호출측 `style.borderRadius`·className.
  - `<AugmentImage iconPath size alt? fallback?>`: 로컬 아이콘(`/img/augments_*.png`) → CDragon large → base → small → fallback. contain·bare. 희귀도 글리프는 호출측이 `fallback={<Icon … size={Math.round(size * 0.62)} />}`로 준다.
  - `imagePreconnectLinks`(`{rel:'preconnect', href}[]`, ddragon·communitydragon). crossOrigin 없음(img가 anonymous가 아니라서).
- 주의점
  - 프리렌더 HTML의 img가 hydrate 전에 끝나면 load·error 이벤트를 놓친다 → 마운트 때 `img.complete`로 한 번 확인(이벤트가 이미 왔으면 건너뜀). JS 전에는 페이드 이미지가 opacity 0이다.
  - 실패한 주소 기억(앱의 메모리 캐시)은 안 했다 — 재마운트하면 large 404부터 다시 시도한다(브라우저 캐시가 대부분 흡수). 목록이 깜빡이면 모듈 Map으로 성공 단계를 기억하면 된다(단, hydrate 첫 렌더는 0부터여야 불일치가 없다).
- 사용자가 볼 것: 없음(화면에 아직 쓰는 곳 없음). W-11·W-13·W-16 등이 쓰기 시작하면 그 화면에서 본다.
