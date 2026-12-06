---
id: W-32
title: 마이페이지
wave: W2
status: todo
depends: W-03, W-15
owns: web/src/features/mypage/
spec: mypage.md §1
rn: src/features/mypage/screens/mypage-screen.tsx
app: I-32
---

# W-32 마이페이지

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
마이페이지를 만든다.

## 체크리스트
- [ ] 테마(시스템·라이트·다크)·언어
- [ ] 데이터 관리 행
- [ ] 정보: 앱 버전 `web · <커밋 해시>`, 패치, 앱 다운로드(App Store·Play), GitHub, 피드백, 개인정보처리방침
- [ ] Riot 고지문(앱 원문)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-32` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
