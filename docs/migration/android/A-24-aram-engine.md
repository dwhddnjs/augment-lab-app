---
id: A-24
title: 칼바람 엔진
wave: W2
status: done
depends: A-02a, A-12a
owns: native/android/app/src/main/java/com/augmentlab/core/aram/, native/android/app/src/test/java/com/augmentlab/core/aram/
spec: aram.md §2, android-mapping.md
rn: src/features/aram/{rarity-odds,transmute}.ts, src/features/aram/hooks/use-aram.ts, scripts/{check-rarity-odds.mjs,check-transmute.ts}
ios: docs/migration/ios/I-24-aram-engine.md
---

# A-24 칼바람 엔진

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
드래프트 규칙 전체를 UI 없는 상태 머신으로 만든다. 화면(I-25b)은 이 상태만 그린다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 확률표 2종, `rollRarity`, `drawOfRarity`, `cardPool`(판도라 첫 라운드 제외)
- [x] 리롤: 슬롯마다 라운드당 1회, 희귀도 유지, command-line 첫 리롤 승급, heartsteel 스티커 유지·빈칸 50%
- [x] `applyPick`: 전환 3종, 판도라, 연쇄 없음, transmuted 표시, 원본 불변
- [x] 상태 머신: 라운드 수, 펜타킬 스킬 선택 2회, 스티커 진행, `done` → 아이템 화면 파라미터
- [x] 난수 주입
- [x] 테스트: `check-rarity-odds.mjs` + `check-transmute.ts` 항목 전부 + 헤드라이너별 한 판 시뮬레이션(끝까지 진행되는지)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-24` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-24-aram-engine.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-24 완료
- **만든 것** (`core/aram/`)
  - `AramRules` — 확률표 2종·`rollRarity`·`drawOfRarity`·`cardPool`·`applyPick`(`PickOutcome(picked, granted)`)
  - `AramDraft` — 상태 머신 클래스. `reroll(idx)`·`pick(idx)`·`pickSkill(skill)`만 상태를 바꾼다. 난수는 생성자 `rng: Random`으로 주입
  - `HeadlinerProgress`(타입 있는 id) + `toBuildHeadliner()` — 저장할 때 A-04a `BuildHeadliner`로 바꾼다
- **테스트** (`AramTest` 8개): `check-rarity-odds.mjs`(20만 회 ±3%p)·`check-transmute.ts` 전부 + 헤드라이너 13종 × 50판 끝까지 시뮬레이션(리롤 섞음) + 리롤 희귀도·스티커 유지 + 커맨드 라인 해킹. 판도라 1라운드 제외를 일부러 지우면 2개 실패하는 것 확인.
- **주의점 (A-25b가 볼 것)**
  - `AramDraft`는 일반 클래스라 Compose가 바뀐 걸 모른다. 화면은 `remember { AramDraft(...) }`로 들고, 호출 뒤 다시 그리게 상태 카운터를 올리거나 필요한 값을 state로 옮긴다.
  - RN처럼 펜타킬 마지막 `pickSkill`은 상태에 넣지 않는다 → 저장할 스킬은 **결과의 `progress`** 에서 꺼낸다.
  - 저장: `augmentIds = picked.map { it.id }`, `transmutedIds = picked.filter { it.transmuted }.map { it.id }`, `headliner = result.progress.toBuildHeadliner()`.
  - 라운드 표시(worlds 5, kda 4/4에서 멈춤)는 화면 몫이다.
