---
id: W-52
title: 배포·검색 등록
wave: W4
status: todo
depends: W-51
owns: (직렬)
spec: README §배포
rn: —
app: I-43
---

# W-52 배포·검색 등록

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다.

## 목표
Cloudflare Pages에 올리고 검색엔진에 등록한다.

## 체크리스트
- [ ] Pages 프로젝트 연결(`augmentlab.pages.dev`, 선점 시 대안)·`wrangler pages deploy`·프리뷰 확인
- [ ] 등록 절차 문서: Google Search Console·네이버 서치어드바이저·Bing(IndexNow)·다음
- [ ] sitemap 제출
- [ ] 스토어 설명·README에 웹 링크 안내

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] Cloudflare 로그인·소유확인 코드 입력(사용자 계정 필요)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
