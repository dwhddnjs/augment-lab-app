---
id: W-03
title: 설정·번역
wave: W0
status: todo
depends: W-00
owns: web/src/core/settings/, web/src/infra/settings/
spec: storage.md §5
rn: src/lib/i18n.ts, src/hooks/{use-locale,use-theme,use-theme-preference}.ts
app: I-03
---

# W-03 설정·번역

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
테마·언어 설정과 `L10n` 번역 사전을 만든다.

## 체크리스트
- [x] `theme:v1`(기본 dark)·`locale:v1` 읽기·쓰기 + 외부 스토어 훅(`useSyncExternalStore`)
- [ ] 부트 스크립트(스텁 채움) — 첫 페인트 전에 `data-theme` 결정, 시스템 테마 따라가기
- [ ] 로케일은 경로가 이긴다. 저장값으로 자동 리다이렉트하지 않는다. 언어를 바꾸면 경로를 옮긴다
- [ ] `L10n({ko, en})` → `L.t(locale)("키")`, 키 누락 시 en 폴백 + 테스트

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-03` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 새로고침해도 테마가 깜빡이지 않는다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
