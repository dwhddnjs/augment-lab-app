---
id: W-10
title: GlassSurface·GlassButton
wave: W1
status: todo
depends: W-01
owns: web/src/ui/surface/
spec: design-system.md §2.2~§2.5·§4
rn: src/components/ui/glass-*.tsx
app: I-10
---

# W-10 GlassSurface·GlassButton

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
유리 표면과 버튼을 만든다(Android의 iOS 26 근사 → backdrop-filter).

## 체크리스트
- [ ] GlassSurface — fill·rim·0.75 테두리, `backdrop-filter` 미지원 시 불투명 폴백
- [ ] GlassButton 44 원형·accent 변형·눌림 0.7·`:focus-visible`
- [ ] RerollButton

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-10` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
