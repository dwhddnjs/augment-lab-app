---
id: W-33
title: 데이터 관리
wave: W2
status: todo
depends: W-03, W-04, W-15
owns: web/src/features/data-manage/
spec: mypage.md §2, storage.md §3
rn: src/features/mypage/screens/data-manage-screen.tsx, src/lib/backup.ts
app: I-33
---

# W-33 데이터 관리

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
백업·복원·초기화를 만든다.

## 체크리스트
- [ ] 백업 → `.alab` 다운로드
- [ ] 복원 → 파일 선택 → `parseBackup` → "빌드 N개로 교체" 확인 → 적용
- [ ] busy 가드(파일 창 `cancel` 이벤트로 해제)
- [ ] 복원 뒤 테마·로케일 재적용(로케일이 바뀌면 경로 이동)
- [ ] 초기화

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-33` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 앱 ↔ 웹 백업 왕복

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
