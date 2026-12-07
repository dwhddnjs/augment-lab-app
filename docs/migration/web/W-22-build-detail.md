---
id: W-22
title: 빌드 상세
wave: W2
status: done
depends: W-04, W-11, W-12b, W-13
owns: web/src/features/build-detail/
spec: home-builds.md §4, design-system.md §3.8
rn: src/features/builds/screens/build-detail-screen.tsx
app: I-22
---

# W-22 빌드 상세

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
빌드 상세를 만든다. 당겨서 확대는 뺀다.

## 체크리스트
- [x] 스플래시 배너 + 스크롤 접힘
- [x] 섹션 5개(헤더·헤드라이너·증강·아이템·스탯)
- [x] 삭제 → 확인 → 목록
- [x] `saved=1`이면 뒤로 = 홈
- [x] 모르는 id → 안내 문구

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-22` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 저장 직후 상세에서 뒤로 가면 홈이다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `BuildDetailPage.tsx`(props 그대로) + `build-detail.module.css`.
  - 모바일(spec §3.8): 스플래시 배너 300(fixed) → 스크롤 276에서 0, `surface.base` 그라데이션 6단. 머리 바(뒤로 · 챔피언 이름 · 삭제)는 접힘 45~80%에서 바탕(시트 유리)·이름 페이드 인. 시트 = 배너와 24 겹침, 위 모서리 xxl, hairline. 스크롤 값은 CSS 변수(`--bh`·`--fade`)로만 넘겨 리렌더 없음. 당겨서 확대 없음.
  - 데스크톱(시안 d-BuildDetail): 셸 상단 바 아래 배너 380(접힘 없음), 뒤로·삭제를 배너 위, 챔피언 머리(아이콘 104)가 배너 아래쪽에 겹치고 본문 2열(헤드라이너·증강 | 아이템·스탯, 1.25:1, 간격 40).
  - 섹션: 챔피언 머리(아이콘·이름·칭호·역할 칩·날짜 `toLocaleDateString`) · `HeadlinerSummary` · 증강(`DetailCardRow` + `AugmentTile`, 희귀도색, 전환은 `transmutedIds`로 "전환: ") · 아이템(인셋 그룹, `formatItemStats`·`cleanItemDescription`, 있을 때만) · 합산 스탯(`ItemStatPanel`).
  - 빌드는 처음 읽은 값을 붙잡는다(삭제 뒤 나가는 동안 내용 유지). 로딩 = 빈 화면, 없음 = "빌드를 찾을 수 없어요".
  - 뒤로: `saved=1`이면 홈으로 replace, 아니면 `nav.back('/builds')`. 삭제 → 확인창 → `removeBuild` → 같은 뒤로.
- 화면 확인(Playwright 헤드리스, 자기 포트 5261, 1440·iPhone 15): 헤드라이너(꿀벌)·증강 5(전환 1)·아이템 4·스탯, 모바일 스크롤 300 → 머리 페이드 1, 삭제 → 목록·빌드 0, 모르는 id → 안내, `/tierlist` → `/build?id=…&saved=1` → 뒤로 → `/home`. 콘솔 오류 0.
- 테스트: `build-detail.test.ts`(배너 높이·페이드·날짜).
- 주의점: 리뷰 요청(앱 `saved` 1초 뒤)은 웹에 없음. 데스크톱 배너는 셸 상단 바 아래에서 시작(시안은 상단 바 뒤까지 — 셸 소유라 안 건드림).
