---
id: W-10
title: GlassSurface·GlassButton
wave: W1
status: done
depends: W-01
owns: web/src/ui/surface/
spec: design-system.md §2.2~§2.5·§4
rn: src/components/ui/glass-*.tsx
app: I-10
---

# W-10 GlassSurface·GlassButton

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
유리 표면과 버튼을 만든다(Android의 iOS 26 근사 → backdrop-filter).

## 체크리스트
- [x] GlassSurface — fill·rim·0.75 테두리, `backdrop-filter` 미지원 시 불투명 폴백
- [x] GlassButton 44 원형·accent 변형·눌림 0.7·`:focus-visible`
- [x] RerollButton

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-10` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 한 일
- `ui/surface/Glass.tsx` + `glass.module.css`: GlassSurface·GlassButton. 값은 Android `ui/surface/Glass.kt`(iOS 26 근사) 그대로, 뒤 흐림은 `backdrop-filter`(`@supports` 밖은 불투명 채움).
- `ui/surface/RerollButton.tsx` + `reroll.module.css`: 36 원, 사용 후 잠김, 해킹 그림 50 + 점멸(CSS keyframes 1300ms, `prefers-reduced-motion`이면 정지). 그림은 copy-assets의 `/img/headliners_command_line_reroll{,_light,_flash}.png`.
- 단위 테스트 `Glass.test.tsx`·`RerollButton.test.tsx`.

**공개 API**
- `<GlassSurface kind?='content'|'chrome' rim?=true …div 속성>` — content = 화면 안 유리(1pt `--ios-content-glass-rim`, 그림자 σ16·아래 6, 흐림 σ4, 뒤 채움 `--ios-content-glass-backdrop-fill`). chrome = 탭바·메뉴·툴바(0.75 `--glass-rim-width` 테두리 위 밝게, 2겹 그림자 `--ios-glass-shadow-alpha`, 흐림 σ1, `--ios-glass-backdrop-fill`). rim=false = 테두리·그림자 없이 채움만. 모서리는 호출측 className/style(`borderRadius: 'var(--radius-lg)'`). 안은 잘린다.
- 흐림·채도·뒤 채움은 쓰는 쪽 CSS에서 `--gl-blur`·`--gl-saturate`·`--gl-backdrop-fill`만 덮는다(예: 메뉴 6px, 툴바 검색 2px·채도 2.6 + `--ios-search-backdrop-fill`).
- `<GlassButton icon?={IconRef} label? tint? destructive? …button 속성>` — 라벨 없으면 원 44(기호 22, `aria-label` 필수 — 타입이 막는다, 넓은 그림자 `--ios-circle-shadow-alpha`, 흐림 σ4·채도 2), 있으면 캡슐(8/16, 16/21 medium). tint = 기호·글자 accent(Android처럼 원은 유리 그대로), destructive = `--status-danger`. 눌림 0.7, `:focus-visible` accent 외곽선, 기본 `type="button"`.
- `IconRef` = `{kind:'mci'|'mi'|'sf', name}`, `cx(...classNames)`(Glass.tsx).
- `<RerollButton used hacked disabled onClick className?>` — aria-label "리롤"/"Reroll"(`useLocale`).

**주의점**
- CSS Modules가 프리렌더 HTML에 `<link>`로 붙는 것을 확인했다(임시로 홈 스텁에 넣어 빌드 → `home-*.css` 링크·해시 클래스, 되돌림).
- spec §2.4 폴백(tint면 accent 채움)이 아니라 Android 기준(tint = 기호만 accent)을 따랐다 — "앱이 이긴다".
- 해킹 그림의 라이트/다크 선택은 가장 바깥 `data-theme`만 본다(라이트 페이지 안 다크 고정 영역에 두면 라이트 그림). 칼바람 화면은 테마를 따르므로 문제없다.
- 유리 렌즈 굴절은 없다(Android와 같음).

**승격 후보**: 없음.

**사용자가 볼 것**: 아직 쓰는 화면이 없다 — W-06(탭바·상단 바)·W-25a(리롤)·W-27(서랍) 이후 화면에서 유리 흐림 강도·테두리, 해킹 리롤 점멸.
