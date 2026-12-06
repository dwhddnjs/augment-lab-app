---
id: W-29a
title: 커스텀 상태
wave: W2
status: done
depends: W-02a
owns: web/src/core/custom/
spec: custom.md §3
rn: src/features/custom/hooks/use-custom-draft.ts
app: I-29a
---

# W-29a 커스텀 상태

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
커스텀 빌드 상태를 옮긴다(최신 네이티브: 증강 최대 6).

## 체크리스트
- [x] 담기·빼기·초기화, 증강 최대 6·아이템 6
- [x] 정렬 + 해시 골든(ko·이름순·233 → `01fe824cb23abbbb`)

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-29a` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 완료
- 한 일: `web/src/core/custom/draft.ts` — iOS `CustomDraft.swift`를 옮긴 `class CustomDraft(data, championId)`(AramDraft처럼 값을 바꾸면 새 배열, 화면은 호출 뒤 다시 읽는다). 테스트 `draft.test.ts`는 iOS `CustomDraftTests` 그대로(정렬 골든 6개·아이템 골든 2개·연타·빼기·초기화·챔피언 변경·savePayload).
- 공개 API
  - 상수·타입: `MAX_AUGMENTS = 6`, `MAX_ITEMS = 6`, `CustomSortKey('default'|'name'|'rarity')`, `PickTarget('augment'|'item')`, `AddResult('added'|'duplicate'|'full')`, `RARITY_RANK`
  - 상태(직접 대입 가능): `data`(로케일 바뀌면 교체) · `championId` · `tier: AugmentRarity|null` · `itemFilter: ItemFilterKey|null`(null = 전체, `ItemFilterBar`와 같은 모양) · `query` · `sort` · 읽기용 `target`·`picked`·`items`
  - 계산(getter): `champion`(없으면 undefined) · `list` · `itemList` · `pickedIds` · `itemIds` · `savePayload: NewBuild | null`
  - 동작: `toggleTarget()`(검색어도 비움) · `add(aug)`/`addItem(item)` → `AddResult` · `remove(id)` · `removeItem(id)` · `clear()`
- 주의점
  - 웹은 "빠른 모드" 토글이 없어(README 웹 적응) `quickMode`는 옮기지 않았다.
  - 이름 정렬은 `Intl.Collator(locale)` + JS 안정 정렬 = RN `localeCompare(b, locale)`와 같은 결과(골든 해시로 확인).
  - 저장은 W-29d가 `savePayload`가 null이면 "저장할 내용이 없어요", 아니면 `saveBuild(payload)`(W-04, 실패 시 throw → 실패 문구) → `openBuild(id)`.
  - React에선 인스턴스를 `useState(() => new CustomDraft(...))`로 들고, 바꾸는 호출 뒤 리렌더 트리거(카운터 등)를 붙이면 된다.
- dev 서버 화면 확인: 화면 없는 core 작업이라 해당 없음(화면은 W-29b~d).
- 승격 후보: 없음
- 사용자가 볼 것: 없음(단위 테스트로 검증)
