---
id: A-12a
title: 헤드라이너 규칙
wave: W1
status: done
depends: A-02a
owns: native/android/app/src/main/java/com/augmentlab/core/headliners/, native/android/app/src/test/java/com/augmentlab/core/headliners/
spec: aram.md §2.1, android-mapping.md
rn: src/features/headliners/rules.ts, scripts/check-headliners.ts
ios: docs/migration/ios/I-12a-headliner-rules.md
---

# A-12a 헤드라이너 규칙

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
헤드라이너 13종의 규칙을 순수 함수로 옮긴다. 난수 생성기를 주입할 수 있게 해 테스트를 결정적으로 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] ID 목록, `cardsFor`, `roundsFor`, `nextRarity`, `skillChoices`, `needsSkillPick`, `rollHeadliner`, `rollRoundStickers`, `rerollSlotSticker`, `anvilCount`
- [x] 테스트: `check-headliners.ts` 항목 전부. 통계 검사는 20만 번 ±1%.

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-12a` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-12a-headliner-rules.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-11-30 · A-12a 완료
- **만든 API** (`core/headliners/HeadlinerRules.kt`)
  - 타입: `HeadlinerId`(13개)·`StickerId`(6개)·`SkillKey`(q/w/e/r). 상수 이름은 PascalCase(`TrueDamage`), RN 문자열은 `.id`, 직렬화도 같은 문자열(`@SerialName`). 문자열 → 타입은 `HeadlinerId.of(s)`(모르면 null).
  - `HeadlinerRules`: `ARAM_ROUNDS`, `draftEventIds`, `rollHeadliner(rng)`, `cardsFor(id)`, `roundsFor(id)`, `nextRarity(r)`, `skillChoices(chosen)`, `rollRoundStickers(rng)`, `rerollSlotSticker(stickers, idx, rng)`, `anvilCount(stickers)`
  - `cardsFor`·`roundsFor`·`anvilCount`는 String을 받는다(저장된 빌드에 모르는 id가 있어도 동작).
- **난수 주입**: `rng: Random = Random.Default`(kotlin.random). 테스트는 `Random(seed)` — iOS의 `SplitMix64` 같은 별도 생성기가 필요 없다. A-24(엔진)도 같은 방식으로 받는다. 난수를 부르는 순서는 RN과 같다.
- **확인**: `check-headliners.ts` 항목 전부(순수 규칙, ko/en 텍스트 키 일치, 통계 20만 회 ±1% — 헤드라이너 균등, 스티커 2명·빈칸 균등, 리롤 50%). `make build`·`make test` 통과(`HeadlinerRulesTest` 6개).
