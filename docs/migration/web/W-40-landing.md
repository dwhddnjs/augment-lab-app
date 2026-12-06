---
id: W-40
title: 랜딩
wave: W3
status: todo
depends: W-15, W-30, W-41
owns: web/src/features/landing/, web/public/landing/
spec: —(시안 d-Landing·m-Landing)
rn: —
app: —
---

# W-40 랜딩

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
검색 유입용 랜딩을 만든다.

## 체크리스트
- [ ] 히어로(카드 3장)·CTA·스토어 배지
- [ ] 기능 소개 4개(앱 스크린샷은 `public/landing/`)
- [ ] 헤드라이너 타일 → 그 헤드라이너로 시작
- [ ] 지금 S티어(TopTierSection)
- [ ] FAQ + FAQPage JSON-LD(`<JsonLd>`)
- [ ] 푸터(Riot 고지·개인정보·GitHub·언어)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-40` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 모바일·데스크톱에서 시안과 같다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
