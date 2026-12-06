---
id: A-28
title: 아이템 선택
wave: W2
status: done
depends: A-04a, A-06b, A-11, A-12b, A-13
owns: native/android/app/src/main/java/com/augmentlab/feature/itemselect/
spec: item-select.md, android-mapping.md
rn: src/features/items/screens/item-select-screen.tsx, src/features/items/hooks/use-item-select.ts, src/features/items/components/{item-grid,item-slot-grid,item-detail-panel,augment-card}.tsx
ios: docs/migration/ios/I-28-item-select.md
---

# A-28 아이템 선택

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
아이템 선택과 빌드 저장을 완성한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 파라미터 방어 파싱, 가로 준비 가드(한 번 준비되면 유지)
- [x] 헤더(X·제목·n/6·✓)
- [x] 필터 바 + 8열 그리드 + 슬롯 트레이(6)
- [x] 상세 패널(챔피언·스탯·헤드라이너 compact·증강 카드)
- [x] 저장(0개 허용, 실패 알림, alive 확인, `openBuild`), 나가기 확인, 스텁의 임시 버튼 제거
- [x] 진입 시 아이템 아이콘 prefetch

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-28` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 저장 → 세로 빌드 상세(회전 1회)
- [ ] 6개 제한
- [ ] 스탯 패널 실시간 변화

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-28-item-select.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `feature/itemselect/` 2개 — 스텁을 채우고 임시 버튼을 지웠다.
  - `ItemSelectScreen.kt`: 가로 준비 가드(`BoxWithConstraints` 가로가 한 번 되면 유지) → 본문. 헤더(X 나가기 확인 · "아이템 선택" heading + "n / 6" label · ✓ 저장 tint), 왼쪽 7(`ItemFilterBar` + 그리드 + 트레이), 오른쪽 3(상세 패널). 저장 실패 AlertDialog.
  - `ItemSelectParts.kt`: `ItemGrid`(8열, 셀 max(36, floor((폭−28)/8)), 위·좌·우 1 테두리, 담김 = accent 2 + 체크 배지, 눌림 0.7), `ItemSlotTray`(6칸 40, 점선 3/3 빈 칸 + "+", 채운 칸 누르면 뺌), `ItemDetailPanel`(챔피언 52·이름·칭호·역할, `ItemStatPanel`, `HeadlinerSummary compact`, 증강 3열 `FlowRow`), `AugmentCard`(이름 다크 = 희귀도 색 / 라이트 = text.secondary).
- 검증: `make build`·`make test` 통과.
- 주의점
  - 파라미터 방어 파싱은 라우트(A-06a)가 이미 한다 — 화면은 `ItemSelectParams`만 받는다.
  - 저장: `BuildStore.save`(동기)에 `transmutedIds`를 RN처럼 항상 넘긴다(빈 목록 포함). 0개 저장 허용, 실패하면 "빌드 저장에 실패했어요", 성공하면 `closeDraft.openBuild(id)`(세로 빌드 상세로 한 번 회전). 동기라 RN `useAlive` 확인이 필요 없다.
  - 인셋은 좌우만(`safeDrawing` Horizontal) — RN `edges={["left","right"]}`.
  - prefetch: 진입 때 아이템 111개 아이콘을 `ImagePrefetch.prefetch`로 받는다(RN `Image.prefetch(urls)`).
  - RN 오른쪽 패널의 `borderTopColor/borderRightColor`는 두께가 없어 그려지지 않는다 — 그리지 않았다.
- 사용자가 볼 것: 위 **사용자 확인** 세 줄(칼바람 한 판 → 아이템 선택).
