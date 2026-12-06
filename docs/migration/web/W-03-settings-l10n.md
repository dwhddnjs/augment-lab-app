---
id: W-03
title: 설정·번역
wave: W0
status: done
depends: W-00
owns: web/src/core/settings/, web/src/infra/settings/
spec: storage.md §5
rn: src/lib/i18n.ts, src/hooks/{use-locale,use-theme,use-theme-preference}.ts
app: I-03
---

# W-03 설정·번역

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
테마·언어 설정과 `L10n` 번역 사전을 만든다.

## 체크리스트
- [x] `theme:v1`(기본 dark)·`locale:v1` 읽기·쓰기 + 외부 스토어 훅(`useSyncExternalStore`)
- [x] 부트 스크립트(스텁 채움) — 첫 페인트 전에 `data-theme` 결정, 시스템 테마 따라가기
- [x] 로케일은 경로가 이긴다. 저장값으로 자동 리다이렉트하지 않는다. 언어를 바꾸면 경로를 옮긴다
- [x] `L10n({ko, en})` → `L.t(locale)("키")`, 키 누락 시 en 폴백 + 테스트

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-03` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 새로고침해도 테마가 깜빡이지 않는다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음. 스텁 `bootScript` 시그니처(문자열 export)는 그대로 두고 내용만 채웠다.
- 참고(W-06): `nav.tsx`에 언어 전환을 두고 싶으면 `infra/settings/settings.ts`의 `localeSwitch(next)`를 그대로 `navigate()`에 넘기면 된다.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07
**한 일**
- `core/settings/theme.ts` — `ThemePreference`('system'|'light'|'dark')·`parseTheme`(없음·모르는 값 → dark)·`resolveTheme`·키 상수 `THEME_KEY`·`LOCALE_KEY`.
- `infra/settings/settings.ts` — kv 위 외부 스토어 `createSetting(kv, key, parse)`(읽기 오류면 마지막 값 유지, 쓰기 실패는 `KvResult`로 돌려줌, 다른 탭 변경 구독). 인스턴스 `themeSetting`·`localeSetting`.
  - 훅 `useThemePreference()` → `{ preference, setPreference }`(서버 스냅숏 dark). `setThemePreference(pref)`는 저장 후 `<html data-theme>`를 바로 맞춘다.
  - `useSetLocale()` → `(next) => void` — `locale:v1` 저장 후 `localeSwitch(next)`로 같은 화면의 다른 로케일 경로로 이동(replace, 검색·해시 유지). 저장값으로 리다이렉트하는 곳은 없다. 지금 로케일은 `app/nav`의 `useLocale()`(경로)로 읽는다.
  - `reloadSettings()` — 데이터 초기화·백업 복원(W-33) 뒤 같은 탭에서 화면·data-theme를 저장값으로 다시 맞춘다.
- `infra/settings/boot-script.ts` — 첫 페인트 전 data-theme. 페이지가 열린 동안 OS 테마 변경(matchMedia change)과 다른 탭의 theme:v1 변경(storage)도 따라간다 → 누가 import하지 않아도 동작한다.
- `core/settings/l10n.ts` — `L10n({ ko, en })` → `L.t(locale)('키')`. en이 정본(키 전부), ko는 일부만 있어도 됨, 키 누락은 en → '' 폴백. en에 없는 키는 타입 오류.
- 테스트: 설정 저장·오류(4) · 부트 스크립트를 가짜 document로 실행(4) · 메모리 라우터 `buildLocation`으로 언어 전환 경로(1) · L10n(4).

**주의점**
- 웹 테마 기본은 dark(앱 RN은 system). 값 문자열·키는 앱과 같다.
- 테마 규칙이 두 곳에 있다: `resolveTheme`(TS)와 부트 스크립트 문자열. 바꿀 땐 둘 다(부트 스크립트 테스트가 규칙을 검사한다).
- 컴포넌트가 실제 light/dark 모드를 알아야 할 일은 아직 없어 훅을 두지 않았다 — 색은 `data-theme` 아래 CSS 변수로 갈린다. 필요해지면 matchMedia를 구독하는 `useThemeMode()`를 여기 더한다.
- `L.t`는 키 타입을 좁힌다. 데이터에서 온 문자열(예: 역할 태그)로 꺼내려면 해당 피처가 자기 사전 타입으로 좁혀 쓴다.

**사용자가 볼 것**
- 새로고침해도 테마가 깜빡이지 않는다(라이트로 저장 → 새로고침). 시스템으로 두고 OS 다크/라이트를 바꾸면 바로 따라간다.
- 언어 전환 UI는 마이페이지(W-32)가 `useSetLocale()`로 붙인다 — 그 전엔 화면에서 볼 곳이 없다.
