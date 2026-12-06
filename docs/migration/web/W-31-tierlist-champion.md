---
id: W-31
title: 티어리스트 챔피언 페이지
wave: W2
status: todo
depends: W-02b, W-11, W-13, W-15
owns: web/src/features/tierlist/champion/
spec: tierlist.md §2, design-system.md §3.7
rn: src/features/tierlist/screens/tierlist-champion-screen.tsx, src/features/tierlist/hooks/*
app: I-31
---

# W-31 티어리스트 챔피언 페이지

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`/tierlist/<챔피언>` 페이지를 만든다(SEO 롱테일).

## 체크리스트
- [ ] 헤더(아이콘·이름·태그·TierMark·승률·픽률)
- [ ] 증강 그룹 prismatic→gold→silver, 6개 미리보기 + 펼치기(맨 위 스크롤 → 50ms마다 12개)
- [ ] 아이템: 스펠 pill·빌드 순서·상황별
- [ ] `key={champion}`, 모르는 slug → 404
- [ ] 뒤로: 갈 곳 없으면 목록

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-31` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
