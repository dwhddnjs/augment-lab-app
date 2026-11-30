---
id: A-15
title: 소형 공용 (MoreLink·SettingsRow·TierMark)
wave: W1
status: done
depends: A-01
owns: native/android/app/src/main/java/com/augmentlab/ui/common/
spec: design-system.md §2.9, android-mapping.md
rn: src/components/ui/{more-link,settings-row}.tsx, src/features/tierlist/components/tier-mark.tsx
ios: docs/migration/ios/I-15-common-ui.md
---

# A-15 소형 공용 (MoreLink·SettingsRow·TierMark)

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
여러 피처가 쓰는 작은 조각 3개를 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `MoreLink`
- [x] `SettingsRow`
- [x] `TierMark`(heading·label 크기)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-15` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] (선택) Android Studio Preview `공용 다크/라이트`(`ui/common/Common.kt`) — S~D 배너 그라데이션·테두리가 RN 티어리스트와 같다
- [ ] 티어 글자가 RN처럼 자간 절반만큼 왼쪽에 놓인다(아래 주의점 — 확신 70%)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-15-common-ui.md`
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-04 마이페이지·데이터 관리 행: 행 오른쪽 값(앱 버전·패치)과 쉐브론이 RN보다 흐리다(RN은 값 흰색·쉐브론 밝음). 테마·언어 행은 행 오른쪽 값만 눌러야 메뉴가 열린다(RN은 행 전체). 데이터 관리 제목이 RN은 가운데, 네이티브는 왼쪽.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `ui/common/Common.kt` 하나에 셋 + Preview(다크·라이트)
  - `MoreLink(label, modifier, onClick)` — label accent + chevron 12, gap 2, 눌림 표시 없음
  - `SettingsRow(label, icon: IconRef, iconColor, modifier, value, description, labelColor, onClick)` — 아이콘 17(폭 26) · 간격 12 · 라벨 17/설명 13(iOS 본문·footnote) · 값 · chevron 13. `onClick`이 있을 때만 행 전체 클릭(물결)·chevron
  - `TierMark(tier, type: TypeStyle, shape, modifier)` — 가로 그라데이션 1A→A6→1A, 테두리 1(66), 800, 자간 heading 2 · label 1
- 검증: 최신 dev(A-11·A-04b·A-12b 머지 후) 위로 rebase → `make build`·`make test` 통과.
- 주의점
  - **I-41-04 반영**: 값·설명·chevron은 기본 글자색(text.primary). RN `secondaryLabel`은 색 이름 변환 실패로 실제 화면에서 기본색이었다. 클릭은 행 전체(테마·언어 메뉴도 행에 붙인다 — A-32).
  - SettingsRow는 행 내용만. 둥근 그룹 카드(`surface.raised`)·구분선·행 높이 맞춤은 호출측(A-32·커스텀 설정 서랍).
  - MoreLink hitSlop 8: 따로 넣지 않았다. Compose가 48dp보다 작은 클릭 영역을 넓혀 준다.
  - TierMark 자간: RN iOS는 자간을 글자 뒤에만 붙여 한 글자가 자간 절반만큼 왼쪽으로 치우친다고 보고 `offset(-자간/2)`로 맞췄다(Android는 앞뒤 반씩). RN 캡처와 다르면 offset 한 줄을 지운다.
  - 글자색은 `text.primary` 직접(RN ThemedText 기본) — 감싼 쪽의 content color를 따르지 않는다.
- 사용자가 볼 것: 위 **사용자 확인**.
