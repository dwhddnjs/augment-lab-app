---
id: W-14
title: BuildCard·날짜·삭제
wave: W1
status: done
depends: W-02a, W-04, W-05, W-12b, W-15
owns: web/src/ui/builds/
spec: home-builds.md §2
rn: src/features/builds/components/build-card.tsx, src/features/builds/utils/date.ts
app: I-14
---

# W-14 BuildCard·날짜·삭제

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
빌드 카드와 삭제 동작(웹 적응)을 만든다.

## 체크리스트
- [x] BuildCard — 배경 이미지·그라데이션·헤드라이너 로고·날짜 pill·증강 아이콘
- [x] BuildDate(오늘·어제·M.D)
- [x] 삭제: 터치 500ms 누름, `contextmenu`, 호버·포커스 시 보이는 삭제 버튼 → ConfirmDialog
- [x] `-webkit-touch-callout:none`

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-14` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 폰에서 길게 누르면 삭제 확인이 뜨고 텍스트 선택 메뉴는 안 뜬다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 한 일
- `ui/builds/date.ts` — `dayLabel(iso, locale, now?)`(오늘·어제·M.D·다른 해 Y.M.D, 로컬 자정 기준, 못 읽으면 '') · `isWithinWeek(iso, now?)`(홈 "최근 7일").
- `ui/builds/BuildCard.tsx` — 앱 BuildCard 1:1(centered splash, scrimDark, 헤드라이너·커스텀일 때 모서리 scrim·색 테두리·글로우 `0 6px 14px -8px`, 배지 = 헤드라이너 로고(small 우선)/커스텀 `tune-variant`, 날짜 pill 26, 증강 타일 26·간격 4, 넘치면 마지막 칸 `+n`, 눌림 0.92). 카드는 `data-theme="dark"` 고정.
- 삭제(웹 적응): 터치·펜 500ms 누름(10px 넘게 움직이면 취소, 뒤따르는 포인터 클릭은 삼킴) · `contextmenu`(우클릭·메뉴 키·Android 길게 누르기, 두 번 열지 않음) · 마우스 호버(`hover:hover`)·키보드 포커스 때 날짜 pill 자리에 뜨는 삭제 버튼 → 모두 `onDelete`. 카드에 `user-select:none`·`-webkit-touch-callout:none`·탭 하이라이트 없음.
- `ConfirmDeleteBuild` — W-15 `ConfirmDialog`(destructive·accent) + W-04 `removeBuild`. 던지면 `toast('빌드를 삭제하지 못했어요')`(앱은 조용히 넘김).
- 모서리 scrim: 앱 단위 좌표 (0,0)→(0.6,0.3)을 비율 0.7 카드에서 CSS로 옮겨 `125.5deg, 0 / 20.2% / 44.85%`.

### 공개 API
- `<BuildCard build width onOpen onDelete />`(높이 = width ÷ `BUILD_CARD_ASPECT` 0.7) · `<ConfirmDeleteBuild build={SavedBuild|null} onClose />`(목록 화면에 하나) · `dayLabel` · `isWithinWeek` · `stageColor` · `augmentFit` · `LONG_PRESS_MS`.

### 주의점
- `width`는 숫자(증강 칸 수 계산). 반응형 그리드(W-21)는 칸 폭을 재서 넘긴다.
- 화면 확인은 못 했다(이 카드를 쓰는 라우트가 아직 없음) — W-20·W-21이 데스크톱·390에서 본다.
- 한도 100% 경고로 PR은 아직 안 열었다 — 브랜치 `web/W-14` push까지.

### 승격 후보
- 없음

### 사용자가 볼 것
- 폰에서 카드를 길게 누르면 삭제 확인이 뜨고 텍스트 선택·이미지 저장 메뉴는 안 뜬다. 데스크톱 호버 때 날짜 자리의 휴지통 버튼.
