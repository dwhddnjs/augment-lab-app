---
id: W-14
title: BuildCard·날짜·삭제
wave: W1
status: todo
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
- [ ] BuildCard — 배경 이미지·그라데이션·헤드라이너 로고·날짜 pill·증강 아이콘
- [ ] BuildDate(오늘·어제·M.D)
- [ ] 삭제: 터치 500ms 누름, `contextmenu`, 호버·포커스 시 보이는 삭제 버튼 → ConfirmDialog
- [ ] `-webkit-touch-callout:none`

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-14` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 폰에서 길게 누르면 삭제 확인이 뜨고 텍스트 선택 메뉴는 안 뜬다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
