---
id: W-24
title: 칼바람 엔진
wave: W2
status: done
depends: W-12a
owns: web/src/core/aram/
spec: aram.md §2
rn: src/features/aram/{rarity-odds,transmute}.ts, src/features/aram/hooks/*
app: I-24
---

# W-24 칼바람 엔진

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
칼바람 드래프트 상태 머신을 옮긴다.

## 체크리스트
- [x] 희귀도 확률·뽑기(±3%p 골든)
- [x] 선택·전환 `applyPick`, 리롤 1회
- [x] 난수 주입(`seed`) — 같은 시드면 같은 결과
- [x] 끝 처리

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-24` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · W-24 완료
- **한 일**: `web/src/core/aram/rules.ts`(희귀도·뽑기·전환, iOS `AramRules`), `draft.ts`(상태 머신 `AramDraft`, iOS·Android `AramDraft` 그대로), `aram.test.ts`(RN check-rarity-odds·check-transmute, iOS `AramTests` 전부 — `simulateFullDraft` 13종 × 시드 0..49, 짝수 시드 리롤, W-12a 골든과 같은 범위).
- **공개 API**
  - `core/aram/rules.ts`: `RARITY_ODDS`·`COMMAND_LINE_ODDS`(`RarityOdds`), `PANDORA_ID`, `TRANSMUTE_IDS`, `rollRarity(table?, random?)`, `drawOfRarity(pool, rarity, count, random?)`, `cardPool(all, exclude, picked)`, `applyPick(chosen, picked, all, exclude:Set, random?)→{picked, granted}`
  - `core/aram/draft.ts`: `new AramDraft(pool, headliner?, random?)` — 필드 `progress`·`round`·`currentCards`·`picked`·`taken`·`rerolled`·`slotStickers`, getter `rounds`·`cardCount`·`needsSkillPick`·`hacked`, 메서드 `reroll(idx)→Augment|null`·`pick(idx)→AramPickResult`·`pickSkill(skill)→AramPickResult`. 타입 `HeadlinerProgress`(BuildHeadliner와 같은 모양)·`AramPickResult{picked, progress, done}`
- **화면(W-25b)에서 쓰는 법**: `useRef(new AramDraft(gameData.augmentPool, headliner, seed === undefined ? Math.random : seededRandom(seed)))` + 호출 뒤 `useReducer` 카운터로 다시 그린다. 바뀐 필드는 매번 새 배열이라 메모에 그대로 넣어도 된다. 끝 처리: `done`이면 `nav.items({ champion, picked: r.picked.map(a => a.id), headliner: r.progress })`.
- **주의점**
  - `DraftItemsState.picked`가 id 배열이라 전환으로 받은 증강의 `transmuted` 표시가 아이템 선택·빌드 저장으로 넘어가지 않는다. 앱(`pushItems(picked: Augment[])`)과 맞추려면 W-06/W-28이 정할 것.
  - 펜타킬 두 번째 스킬은 상태에 넣지 않는다(결과의 `progress`에만 있다) — 네이티브와 같다.
  - 시드 수열은 W-12a `seededRandom`(SplitMix64)이지만 네이티브와 바이트 일치는 아니다(소비 순서·정수 변환이 다름). 같은 것은 시드 범위와 불변식이다.
  - 화면이 없는 core 작업이라 dev 서버 확인은 해당 없음(빌드·e2e는 통과).
- **승격 후보**: 없음
- **사용자가 볼 것**: 없음(단위 테스트로 검증)
