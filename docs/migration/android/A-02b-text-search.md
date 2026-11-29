---
id: A-02b
title: 텍스트 정리·초성 검색·마크 텍스트
wave: W0
status: todo
depends: A-02a
owns: native/android/app/src/main/java/com/augmentlab/core/text/, native/android/app/src/test/java/com/augmentlab/core/text/
spec: data.md §4·§5, android-mapping.md
rn: src/lib/hangul.ts, src/lib/augment-text.ts, src/features/items/text.ts, src/features/headliners/marked.ts
ios: docs/migration/ios/I-02b-text-search.md
---

# A-02b 텍스트 정리·초성 검색·마크 텍스트

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
화면 곳곳에서 쓰는 순수 텍스트 함수를 옮긴다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] `matchName` — 초성 규칙 그대로(섞인 질의는 불일치)
- [ ] `cleanAugmentDescription` — 13단계 정규식을 순서 그대로
- [ ] `cleanItemDescription` — `<stats>` 블록 제거 후 정리
- [ ] 마크 텍스트 파서: `[(key, text)]` 조각 + `stripMarks`
- [ ] 치환 헬퍼: 첫 1회만 치환 (`{n}` `{spell}` `{patch}` `{date}`)
- [ ] 테스트: 초성 일치·불일치 예, 아이템 3153 결과, 짝 안 맞는 마크 태그. 기대값은 RN 함수를 `npx tsx -e`로 직접 실행해 뽑은 골든 값으로 비교한다(손으로 계산하지 않는다).

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `make -C native/android test` 통과
- [ ] `bash docs/migration/status.sh diff A-02b` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-02b-text-search.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
