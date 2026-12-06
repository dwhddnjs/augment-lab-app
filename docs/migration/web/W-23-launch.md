---
id: W-23
title: 모드 선택·챔피언 선택
wave: W2
status: todo
depends: W-12a, W-16
owns: web/src/features/launch/
spec: launch.md §1·§2, design-system.md §3.3
rn: src/components/navigation/mode-select-overlay.tsx, src/features/champions/**
app: I-23
---

# W-23 모드 선택·챔피언 선택

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`?launch=` 오버레이로 모드·챔피언을 고른다.

## 체크리스트
- [ ] 모드 선택 — 모바일: `+` 위 원 버튼 2개, 데스크톱: 버튼 아래 팝오버(시안 d-Launch)
- [ ] 챔피언 선택 — ChampionGrid, ✓는 선택 전 40% 비활성, 연타 가드
- [ ] 스크롤 시작 시 검색 처리(빈 질의면 취소, 아니면 키보드만 내림)
- [ ] `search.ts` 방어 파싱 + 테스트
- [ ] 시작 → 드래프트로 replace

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-23` → owns 밖 변경 없음
- [ ] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
