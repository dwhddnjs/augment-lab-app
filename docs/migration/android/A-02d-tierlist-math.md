---
id: A-02d
title: 티어리스트 계산
wave: W0
status: todo
depends: A-02a
owns: native/android/app/src/main/java/com/augmentlab/core/tierlist/, native/android/app/src/test/java/com/augmentlab/core/tierlist/
spec: data.md §7·§8, android-mapping.md
rn: src/features/tierlist/tiers.ts, src/features/tierlist/hooks/use-augment-groups.ts, scripts/check-tierlist.ts
ios: docs/migration/ios/I-02d-tierlist-math.md
---

# A-02d 티어리스트 계산

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
티어 섹션과 증강 그룹 계산을 옮긴다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] `TIERS`, `augTierOf`, `pct`, `tierSections(match:)`, `findTierRow(key:)`
- [ ] `augmentGroups(row:pool:)` — 희귀도 순서, 안정 정렬
- [ ] 테스트: `check-tierlist.ts` 항목 전부

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `make -C native/android test` 통과
- [ ] `bash docs/migration/status.sh diff A-02d` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-02d-tierlist-math.md`
- iOS 승격 후보:
  - ~~**I-02c 후속**~~ → `native/fix-merge`에서 반영 완료(1.45가 RN처럼 "1.4"로 표시됨, 테스트 추가). `formatItemStats`의 `oneDecimal`(= `rounded()`)을 이 작업의 `jsToFixed(_:1)`로 바꾸면 반올림 동률까지 RN과 같아진다. 두 PR이 모두 머지된 뒤 한 줄만 고치면 된다(같은 모듈이라 호출만 하면 됨).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
