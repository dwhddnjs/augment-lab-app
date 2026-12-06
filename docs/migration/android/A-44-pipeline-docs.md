---
id: A-44
title: 데이터 파이프라인·문서
wave: W3
status: done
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
- [x] `npm run data:refresh` → JSON 갱신 → `make -C native/android build`로 `assets/data/`에 반영되는지 확인
- [x] `augment-check` 스킬과 CLAUDE.md 명령·아키텍처 섹션에 Android(`native/android`) 추가(RN 섹션은 R-01까지 유지)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] (없음)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-44-pipeline-docs.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-03 · 완료 (6a)
- 파이프라인 리허설(워크트리에서 실행 → 확인 후 되돌림, 데이터 커밋 안 함):
  1. 기준 빌드 → `build/generated/assets/copyDataJson/data/` JSON 15개 = `src/` 원본과 바이트 동일, debug APK `assets/data/` 15개.
  2. `npm run data:refresh` 성공 — DDragon 16.16.1 → 16.23.1, `docs/index.html` 재생성(아이템 110).
  3. `make -C native/android build`(증분) → 15개 모두 갱신본과 동일, APK 안 `version.json` 16.23.1. glob 입력이라 JSON만 바뀌어도 다시 복사됨.
  4. `make -C native/android test` → 111개 중 1건 실패: `GameDataTest.itemPoolKeepsItemOrder` 111 → 110. iOS I-44와 같은 원인(폭풍갈퀴 id `3097` → `3095`) — 파이프라인 문제 아님.
- 문서: CLAUDE.md에 Android 명령(`make build/test/release`)·"네이티브 Android 아키텍처" 절 추가, RN의 "Android 지원 코드 제거" 문장에 `native/android`는 별개라고 밝힘(RN 섹션은 R-01까지 유지). `augment-check` 스킬에 Android 빌드·테스트, glob이라 새 JSON 등록 불필요, 로컬 아이콘 Android 등록(drawable + `LOCAL_AUGMENT_NAMES`), Android 카드 위치 추가.
- 주의점: 실제 16.23.1 반영은 범위 밖 — 하려면 `aram-item-ids.json` 3097→3095와 옛 빌드 itemIds 별칭을 RN·iOS·Android 셋 다에.
