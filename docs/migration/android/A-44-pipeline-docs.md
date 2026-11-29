---
id: A-44
title: 데이터 파이프라인·문서
wave: W3
status: todo
depends: A-43
owns: (직렬 — 이 작업 중에는 다른 Android 작업을 돌리지 않는다)
spec: -
rn: package.json scripts, .agents/skills/augment-check/SKILL.md, CLAUDE.md
ios: docs/migration/ios/I-44-pipeline-docs.md
---

# A-44 데이터 파이프라인·문서

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
패치 대응 흐름이 Android에서도 그대로 도는지 확인하고 문서를 바꾼다.

## 체크리스트
- [ ] `npm run data:refresh` → JSON 갱신 → `make -C native/android build`로 `assets/data/`에 반영되는지 확인
- [ ] `augment-check` 스킬과 CLAUDE.md 명령·아키텍처 섹션에 Android(`native/android`) 추가(RN 섹션은 R-01까지 유지)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] (없음)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-44-pipeline-docs.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
