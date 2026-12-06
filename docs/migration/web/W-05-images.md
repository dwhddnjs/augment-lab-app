---
id: W-05
title: GameImage — 폴백·lazy·페이드
wave: W0
status: todo
depends: W-02a
owns: web/src/infra/images/, web/src/ui/image/
spec: data.md §3, design-system.md §2.8
rn: src/components/ui/game-image.tsx
app: I-05
---

# W-05 GameImage — 폴백·lazy·페이드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
게임 이미지를 한 컴포넌트로 통일한다.

## 체크리스트
- [x] 폴백 체인(URL 목록 순서대로)
- [x] `loading=lazy`·`decoding=async`·width/height 필수(CLS 0)
- [x] placeholder `surface.raised`, 200ms 페이드
- [ ] CDN preconnect 링크 내보내기(`__root`가 쓴다)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-05` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
