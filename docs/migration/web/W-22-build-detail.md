---
id: W-22
title: 빌드 상세
wave: W2
status: todo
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
- [ ] 스플래시 배너 + 스크롤 접힘
- [ ] 섹션 5개(헤더·헤드라이너·증강·아이템·스탯)
- [ ] 삭제 → 확인 → 목록
- [ ] `saved=1`이면 뒤로 = 홈
- [ ] 모르는 id → 안내 문구

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-22` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 저장 직후 상세에서 뒤로 가면 홈이다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
