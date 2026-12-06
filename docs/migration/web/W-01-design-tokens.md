---
id: W-01
title: 디자인 토큰 — tokens.css·타이포·Icon
wave: W0
status: done
depends: W-00
owns: web/src/design/
spec: design-system.md §1·§4·§5·§7, android-mapping.md
rn: src/constants/theme.ts
app: I-01, A-01
---

# W-01 디자인 토큰 — tokens.css·타이포·Icon

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
앱 토큰을 CSS 변수로 1:1 옮긴다. 이후 모든 화면은 이 변수만 쓴다.

## 체크리스트
- [x] `tokens.css` — 다크·라이트(`[data-theme]`), 희귀도·티어·헤드라이너 색, 간격·반경, 유리 변수(contentGlassFill·rim, 테두리 0.75)
- [x] 타이포 6종 클래스 — 고정 줄높이, 시스템 폰트 스택 + Windows·Linux Pretendard 폴백
- [x] `<Icon kind="mci|mi" name>` — Android와 같은 아이콘 폰트·glyphmap, SF→MCI 표(android-mapping.md)
- [x] 리터럴 검사 테스트 — `web/src/**`(design 제외)의 `#hex`·`rgb(` 리터럴을 실패로

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-01` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 다크·라이트를 바꿔 보면 색이 앱과 같다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- **boot-script(W-03 소유)에 `design/font-boot.ts`의 `fontBootScript`를 이어 붙인다** — Windows·Linux에서 `<html data-font="pretendard">`를 달아 Pretendard 폴백을 켠다. 붙이기 전까지 Windows·Linux는 시스템 글꼴(맑은 고딕 등)로 보인다. CSS만으로는 OS를 가를 수 없고, 스택에 Pretendard를 그냥 넣으면 Android가 한글 폴백으로 2MB 글꼴을 내려받는다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 완료
**한 일**
- `tokens.css`: Theme dark·light(`:root,[data-theme=dark]` / `[data-theme=light]`), 희귀도·티어·스탯 색(모드별), Android `IosSystem` 전체를 `--ios-*`로(유리 `--ios-content-glass-fill`·`--ios-content-glass-rim`, 탭바·메뉴·검색·알림·시트 색, 그림자 알파는 %), 고정 색(HeroOverlay·AugmentCardColors·HeadlinerColors·SkillCardColors·Brand), 간격 `--space-*`·반경 `--radius-*`·`--bottom-tab-inset`·`--hairline`(dppx별)·`--elevation-1`·`--glass-rim-width: 0.75px`. hex 알파 접미사(TierGradientAlpha·StageAlpha·카드 그림자/글로우)는 % 변수로 환산.
- 타이포 `.t-display/.t-title/.t-heading/.t-body/.t-label/.t-caption`(고정 줄높이), body 기본 16/24/500·한글 어절 줄바꿈(`word-break: keep-all`), `--font-sans` 시스템 스택. Pretendard는 `[data-font=pretendard]`일 때만(jsDelivr npm 1.3.9 가변 woff2).
- `Icon.tsx`: `<Icon kind="mci|mi|sf" name size color?>` — 앱이 쓰는 이름만 코드포인트 표(타입으로 이름 검사), `SF` 표(android-mapping §3·IconNames.kt), `hand.raised` 0.865배. 아이콘 `@font-face`·`.icon` 클래스는 tokens.css(루트가 링크하는 유일한 CSS).
- 테스트: 코드포인트 = Android 글리프맵, design 밖 `#hex`·`rgb(`·`rgba(` 리터럴 금지, font-boot UA 분기.

**주의점**
- 다크 고정 영역(헤드라이너 무대·카드 아트·StartCard·빌드 카드 커스텀 accent 등, spec §7)은 컨테이너에 `data-theme="dark"`를 달면 모든 변수가 dark로 다시 잡힌다. `Theme.dark.*` 복사 변수는 따로 없다.
- 알파 붙이기: `color-mix(in srgb, var(--headliner-kda) var(--stage-alpha-glow), transparent)`.
- 아이콘 이름이 표에 없으면 타입 오류 — design/에 한 줄 추가가 필요하다(다른 작업이면 승격 후보).
- Android가 Canvas로 직접 그리는 SF 기호(탭바 house·chart.bar·`+`, 마이페이지 drive·code·envelope·gamecontroller, 데이터 관리 share·trash 등, `Glyphs.kt`)는 옮기지 않았다 — 지금은 MCI 대체 글리프. iOS 26 픽셀 맞춤이 필요하면 W-06·W-15·W-32·W-33이 자기 폴더에 SVG로 그린다.
- Android `Text.kt`의 Roboto→SF 보정(숫자 폭·자간)은 웹이 Apple에서 SF를 그대로 쓰므로 옮기지 않았다.

**사용자가 볼 것**
- 다크·라이트를 바꿔 보면 바탕·글자·accent가 앱과 같다(지금 화면은 스텁이라 이 셋만 보인다).
