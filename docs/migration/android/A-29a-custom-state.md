---
id: A-29a
title: 커스텀 상태 로직
wave: W2
status: done
depends: A-02a, A-02b
owns: native/android/app/src/main/java/com/augmentlab/core/custom/, native/android/app/src/test/java/com/augmentlab/core/custom/
spec: custom.md §3, android-mapping.md
rn: src/features/custom/hooks/use-custom-draft.ts
ios: docs/migration/ios/I-29a-custom-state.md
---

# A-29a 커스텀 상태 로직

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
커스텀 화면의 상태와 규칙을 UI 없이 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 필터(티어 + matchName), 정렬 3종(`RARITY_RANK` → 이름)
- [x] `toggleTarget`(질의 비움), `add`/`addItem` 결과 3종(이전 값 기준 판정), 한도 5/6, 제거, `clear`, `setChampionId`(담은 것 유지)
- [x] 저장 검증과 저장 페이로드
- [x] 테스트: 빠른 연타(연속 add) 시 한도·중복이 정확한지

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-29a` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-29a-custom-state.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-29a 완료
- **만든 것**: `core/custom/CustomDraft.kt` — 불변 `data class CustomDraft(championId, target, tier, itemFilter, query, sort, quickMode, picked, items)`
  - 계산: `champion(data)`, `list(data)`, `itemList(data)`, `pickedIds`, `itemIds`, `savePayload(data)`
  - 동작(새 값을 돌려줌): `toggleTarget()`, `add(a)`/`addItem(i)` → `Pair<CustomDraft, AddResult(Added/Duplicate/Full)>`, `remove`, `removeItem`, `clear()`. 단순 설정은 `copy(tier = …)` 등
  - `GameData`는 들고 있지 않고 계산 때 받는다(로케일이 바뀌어도 담은 것은 유지)
- **화면(A-29d) 사용법**: `var draft by remember { mutableStateOf(CustomDraft(championId)) }` → `val (next, r) = draft.add(a); draft = next`. 클릭 핸들러는 항상 최신 값을 읽어서 연타해도 중복·정원이 정확하다(RN의 스냅샷+prev 이중 판정 불필요). 저장: `savePayload(data)`가 null이면 "저장할 내용이 없어요", 아니면 `store.save(p.championId, p.augmentIds, p.itemIds, custom = true)`, throw면 실패 문구. 저장 중 플래그·이동은 화면 몫.
- **테스트** (`CustomDraftTest` 6개): 연타(같은 것 3번, 정원 초과 7번, 아이템 6개 + 중복), 제거·초기화·챔피언 변경 유지, 토글 시 검색어 비움, 저장 검증, 필터·희귀도 정렬. `make test`·`make build` 통과.
- **주의 — 이름 정렬 (A-41에서 기기로 확인할 것)**
  - JS `localeCompare` 대응으로 `java.text.Collator.getInstance(locale)`를 쓴다. 기기에서는 ICU 기반이라 RN·iOS와 같아야 한다.
  - JVM 단위 테스트의 Collator는 ICU가 아니라서 달랐다: ko에서 라틴이 한글보다 앞, "나다" < "나 다"(공백 무시). 그래서 이름 순서 자체는 JVM 테스트에 넣지 않았다(ICU 의존성 추가 금지).
  - 기기 확인용 골든(JS, 2026-12-01): ko `!느낌표, (괄호), 10단계, 2단계, ㄱ, 가나, 각, 나 다, 나다, 하, ab, Ab, AP, ap 증가, e, é, Zed` / en `!느낌표, (괄호), 10단계, 2단계, ab, Ab, AP, ap 증가, e, é, Zed, ㄱ, 가나, 각, 나 다, 나다, 하`. 커스텀 화면에서 정렬 "이름"을 고르고 RN·iOS와 순서가 같은지 보면 된다.
