---
id: W-20
title: 홈
wave: W2
status: todo
depends: W-12b, W-14, W-15
owns: web/src/features/home/
spec: home-builds.md §1
rn: src/features/builds/screens/home-screen.tsx, src/features/builds/components/{start-card,empty-build-card}.tsx
app: I-20
---

# W-20 홈

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
홈 화면을 만든다. TopTierSection은 스텁을 끼워 둔다(W-30이 채운다).

## 체크리스트
- [ ] StartCard — 무대 조명 4겹, 타일 96×92, 순서 `DRAFT_EVENT_IDS` → `LINEUP`, 연타 방지
- [ ] 최근 빌드(최대 8, 가로 스크롤, 전체 보기)
- [ ] EmptyBuildCard → 모드 선택
- [ ] TopTierSection 자리

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-20` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 타일을 누르면 챔피언 선택이 열리고 헤드라이너가 넘어간다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
