---
id: W-26
title: 헤드라이너 등장 연출
wave: W2
status: done
depends: W-12b
owns: web/src/features/aram/reveal/
spec: design-system.md §3.4
rn: src/features/headliners/components/*reveal*
app: I-26
---

# W-26 헤드라이너 등장 연출

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
헤드라이너 등장 연출을 만든다.

## 체크리스트
- [x] 타이밍 그대로(ReduceMotion 무시 규칙 포함)
- [x] CSS 애니메이션으로 구현(새 의존성 없음)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-26` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 한 일
- `HeadlinerReveal`(스텁 시그니처 그대로 `{ headliner: string; onDone }`)을 채웠다. iOS `Features/Aram/Reveal/HeadlinerReveal.swift`를 정답지로 타이밍·크기·알파를 1:1로 옮겼다: 무대 `--hero-card-base`(data-theme="dark" 고정), wash 700ms inOut(quad), 로고 260×180 opacity·scale 1.08→1 out(cubic) 120/620, aura 460, 세로선 2×hairline·148 scaleY 460/420, 문구 translateX −12 560/620/700 · 420ms, HEARTSTEEL 0.78배, 2600ms 자동 닫기 → 300ms 페이드 → `onDone`(타이머).
- 애니메이션은 CSS 키프레임만(`reveal.module.css`). 곡선은 cubic-bezier로 out(cubic)·inOut(quad).
- 닫기: 클릭·Enter·Space(전체 화면 `<button>`, autoFocus)·Esc. 페이드 중에도 클릭을 받아 뒤 카드를 못 누른다. 이름은 한 줄, 넘치면 `--fit`으로 글자 크기를 줄인다(adjustsFontSizeToFit).
- 모르는 id면 아무것도 안 그리고 바로 `onDone`.
- 단위 테스트 `HeadlinerReveal.test.tsx`(13종 이름·조명색·다크 고정, 모르는 id).

**공개 API**: `HeadlinerReveal({ headliner, onDone })`, `REVEAL_HOLD_MS`=2600·`REVEAL_FADE_MS`=300. W-25b는 드래프트 시작 때 띄우고 `onDone`에서 내린다(z-index 100, position fixed).

**주의점 (앱과 다른 곳)**
- spec은 "ReduceMotion 무시"지만 웹은 `prefers-reduced-motion: reduce`에서 **크기·이동만 빼고**(로고 scale, 선 scale, 문구 translate) 페이드와 모든 타이밍은 그대로 둔다(코디네이터 지시).
- 폰 세로(폭 < 720)는 앱에 없는 배치라 로고 위·문구 아래로 쌓고 선을 가로로 눕혔다(scaleX). 폰 가로(844×390)는 앱 가로 배치 그대로 들어간다.
- 알파 C38·C47·C14·C80은 토큰에 없는 값이라 CSS에 %(21.96·27.84·7.84·50.2)로 적었다(색 리터럴 아님).

**화면 확인** (AramPage에 임시로 붙여 격리 Playwright로 찍고 되돌림, 커밋 안 함): 데스크톱 1440×900 K/DA·HEARTSTEEL, 390×844 en La Ilusión(세로 쌓기), 844×390 커맨드 라인 — 배치·색·로고 정상, 콘솔 오류 없음. 마운트 ≈2.9s 뒤 사라짐, Esc → ≈310ms 뒤 onDone, 줄임 모드에서 transform none 확인. (herdr 탭은 다른 세션과 공유돼 주소가 바뀌어 격리 Playwright로 대신 봤다.)

**승격 후보**: 없음.

**사용자가 볼 것**: W-25b가 붙인 뒤 드래프트 시작 연출(데스크톱·폰 세로).
