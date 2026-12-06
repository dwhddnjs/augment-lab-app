---
id: W-25a
title: 칼바람 카드
wave: W2
status: done
depends: W-11, W-12b
owns: web/src/features/aram/cards/
spec: aram.md §4
rn: src/features/aram/components/*
app: I-25a
---

# W-25a 칼바람 카드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
드래프트 카드를 만든다.

## 체크리스트
- [x] AramCard·SkillCard
- [x] CardMarks(스티커·마크 문구)
- [x] RerollButton 연결

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-25a` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 완료
- 한 일: `features/aram/cards/` — `AramCard.tsx`·`SkillCard.tsx`·`CardMarks.tsx`·`aram-cards.module.css`·`cards.test.tsx`
- 공개 API(W-25b가 쓴다)
  - `<AramCard augment cardWidth rerolled hacked disabled badge? stickerLine? onPick onReroll cardClassName? cardStyle?>` — 누르는 카드는 `<button>`(카드 틀 + 표식 + 스티커 효과 줄), 리롤은 그 밖의 `RerollButton`. 선택·등장 연출은 `cardClassName`·`cardStyle`로 카드 쪽에만 건다. 전환 증강은 안에서 `augmentDisplayName`으로 이름을 바꿔 틀에 넘긴다.
  - `<SkillCard skill championId? cardWidth disabled onPick className? style?>` — 버튼째. `gameData(useLocale())`에서 스킬 문구·스펠·챔피언 얼굴을 읽는다.
  - `CardBadge = 'kda' | 'worlds' | { sticker }`, `cardBadgeFor(headliner, round, slotSticker)` — K/DA·열혈 팬은 `round >= ARAM_ROUNDS`(5번째 보너스)일 때만, 그 밖엔 슬롯 스티커. HEARTSTEEL 라운드면 모든 카드에 `stickerLine={{ sticker: draft.slotStickers[i] }}`(없는 슬롯은 null로 자리만).
  - `BadgeMark`·`StickerMark`·`StickerLabel`·`PORTRAIT_SIZE`도 export.
- 주의점
  - `disabled` 하나가 카드·리롤 둘 다 막는다 — 앱의 `disabled || exitMode != none`은 W-25b가 합쳐서 넘긴다. 1·2·3 키·busy 가드·연출은 W-25b.
  - `display:-webkit-box`는 line-clamp 없이 쓰면 표시 구간 사이 공백을 버린다 → 스킬 카드 본문은 제목만 clamp.
  - 스킬 카드 본문은 폭 110에서 넘친다(실사용 폭은 폰 가로 ~140 이상). 넘치면 카드 안에서 잘리게 `overflow:hidden`. 폰 세로(폭 ~98)에서 펜타킬 스킬 카드는 W-25b가 폭을 다시 볼 것.
- 화면 확인: AramPage에 임시 미리보기(커밋 안 함)를 넣어 dev 서버에서 데스크톱 1920·iPhone 393 폭으로 봤다. K/DA·Worlds 배지, HEARTSTEEL 얼굴(10° 기울임·등급색 테두리)·효과 줄, 빈 효과 줄 자리, 리롤 사용 후 잠김, 해킹 리롤 아트, 스킬 카드(얼굴·펜타킬 로고·문양·[Q]·색 표시) 정상, 콘솔 오류 없음.
- 사용자가 볼 것: 없음(카드는 W-25b 화면에서 보인다).

