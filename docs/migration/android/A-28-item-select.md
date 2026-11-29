---
id: A-28
title: 아이템 선택
wave: W2
status: todo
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
- [ ] 파라미터 방어 파싱, 가로 준비 가드(한 번 준비되면 유지)
- [ ] 헤더(X·제목·n/6·✓)
- [ ] 필터 바 + 8열 그리드 + 슬롯 트레이(6)
- [ ] 상세 패널(챔피언·스탯·헤드라이너 compact·증강 카드)
- [ ] 저장(0개 허용, 실패 알림, alive 확인, `openBuild`), 나가기 확인, 스텁의 임시 버튼 제거
- [ ] 진입 시 아이템 아이콘 prefetch

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-28` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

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
