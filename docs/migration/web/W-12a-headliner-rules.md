---
id: W-12a
title: 헤드라이너 규칙
wave: W1
status: done
depends: W-02a
owns: web/src/core/headliners/
spec: aram.md §2.1
rn: src/features/headliners/rules.ts
app: I-12a
---

# W-12a 헤드라이너 규칙

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
헤드라이너 13종 규칙을 옮긴다.

## 체크리스트
- [x] 규칙 테이블·라운드 수·스티커 규칙
- [x] 골든 테스트 — 13종 × 50판(네이티브와 같은 시드)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-12a` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · W-12a 완료
- **한 일**: `web/src/core/headliners/rules.ts`(RN `rules.ts`·Android `HeadlinerRules.kt` 그대로), `rules.test.ts`(check-headliners 항목 + 골든).
- **공개 API** (`core/headliners/rules.ts`)
  - 상수·타입: `HEADLINER_IDS`·`HeadlinerId`·`isHeadlinerId`, `STICKER_IDS`·`StickerId`, `DRAFT_EVENT_IDS`, `ARAM_ROUNDS`
  - `rollHeadliner(random?)`, `cardsFor(id)`, `roundsFor(id)`, `nextRarity(rarity)`, `skillChoices(chosen)`
  - `rollRoundStickers(random?)`, `rerollSlotSticker(stickers, idx, random?)`, `anvilCount(stickers)`
  - `seededRandom(seed)` → `() => number` — iOS 테스트 `SplitMix64`와 같은 64비트 수열(위 53비트 → [0,1)). W-24 엔진·`?seed=`가 쓸 수 있다.
- **난수 주입**: `random: () => number = Math.random`(core/data/arrays.ts `sampleDistinct`와 같은 모양). 부르는 순서는 RN과 같다(빈칸 위치 → 멤버, 멤버가 붙은 칸 리롤은 확률을 부르지 않음).
- **테스트**: 순수 규칙, ko/en 텍스트 키·`{spell}`·`{n}`, 통계 20만 회 ±1%(헤드라이너 균등, 스티커 2명·빈칸 균등, 리롤 50%), SplitMix64 기준값, 골든 13종 × 50판(시드 0..49, 짝수 시드 리롤 — iOS `simulateFullDraft`와 같은 시드).
- **주의점**
  - 골든은 규칙만으로 흐름을 굴린다(라운드·카드 수·스티커·펜타킬 스킬 두 번). 카드 뽑기·`needsSkillPick`·해킹 리롤은 엔진(W-24) 몫이라 W-24가 같은 시드로 `simulateFullDraft`를 옮긴다.
  - 플랫폼 간 바이트 일치는 아니다: Swift `random(in:)`·Kotlin `Random(seed)`는 각자 알고리즘이라 같은 시드도 결과가 다르다(네이티브끼리도 다름). 같은 것은 시드 범위와 불변식이다.
  - `rerollSlotSticker`는 바뀌지 않을 때도 새 배열을 돌려준다(RN은 같은 참조).
- **승격 후보**: 없음
- **사용자가 볼 것**: 없음(단위 테스트로 검증)
