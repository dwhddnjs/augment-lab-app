---
id: W-51
title: 브라우저 직접 검수 + 보고서
wave: W4
status: todo
depends: W-50
owns: (직렬)
spec: README §테스트
rn: —
app: I-41
---

# W-51 브라우저 직접 검수 + 보고서

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다.

## 목표
모든 화면을 직접 돌고 보고서를 쓴다.

## 체크리스트
- [ ] herdr-web-browser(데스크톱·iPhone·Pixel 폭, 콘솔·네트워크)·iOS 시뮬레이터 Safari로 전 화면
- [ ] `docs/readme/*.png`·시안과 비교, 작은 결함은 바로 고침, 큰 결함은 W-51-0x로
- [ ] 보고서 `docs/verification/<날짜>-web-parity.md` + Artifact — 테스트한 범위(흐름·뷰포트·브라우저 표)와 사용자가 직접 볼 목록

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 보고서의 "사용자가 직접 확인할 목록"

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
