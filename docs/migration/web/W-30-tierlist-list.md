---
id: W-30
title: 티어리스트 목록 + 지금 S티어
wave: W2
status: todo
depends: W-02b, W-05, W-15
owns: web/src/features/tierlist/list/, web/src/features/tierlist/top-tier/
spec: tierlist.md §1
rn: src/features/tierlist/screens/tierlist-screen.tsx, src/features/tierlist/components/*
app: I-30
---

# W-30 티어리스트 목록 + 지금 S티어

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
티어리스트 목록과 홈·랜딩이 쓰는 TopTierSection을 만든다.

## 체크리스트
- [ ] S~D 섹션 + TierMark, 셀 2열(모바일)·4열(데스크톱)
- [ ] 검색(상태만, URL 아님)·빈 상태
- [ ] footer 출처 `{patch}`·`{date}`
- [ ] TopTierSection(스텁 채움)
- [ ] 셀은 `<a href>`(크롤 가능)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-30` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
