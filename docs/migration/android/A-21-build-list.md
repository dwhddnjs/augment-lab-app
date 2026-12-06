---
id: A-21
title: 내 빌드
wave: W2
status: done
depends: A-06a, A-14
owns: native/android/app/src/main/java/com/augmentlab/feature/buildlist/
spec: home-builds.md §3, android-mapping.md
rn: src/features/builds/screens/build-list-screen.tsx, src/features/builds/components/build-filter-bar.tsx
ios: docs/migration/ios/I-21-build-list.md
---

# A-21 내 빌드

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
내 빌드 목록과 필터를 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 2열 그리드(폭 공식), 세그먼트 필터 4종(빌드 있을 때만)
- [x] 빈 상태 2종
- [x] 누르기·길게 눌러 삭제

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-21` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 필터 4종 결과가 RN과 같다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-21-build-list.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-21 완료
- **`BuildListScreen`**(큰 제목·뒤로·접힘은 셸): 2열 `LazyVerticalGrid`, 카드 폭 = (폭 − 2·16 − 12) / 2(`BoxWithConstraints`), 간격 12, 위 8·좌우 16·아래 16. 탭바가 본문 아래에 따로 놓여 겹치지 않아 RN의 `BottomTabInset`은 뺐다.
- **필터**: 빌드가 1개 이상일 때만 그리드 헤더에 `SingleChoiceSegmentedButtonRow` 4종(전체·최근 7일·프리즘·커스텀), 높이 32, 체크 아이콘 없음, 선택 칸 accent/onAccent, 나머지 `surface.raised` + hairline `border.default`. 규칙: 최근 7일 = A-14 `BuildDate.isWithinWeek`, 프리즘 = 조회용 전체 증강(`data.augments`) 중 prismatic id가 하나라도, 커스텀 = `custom`.
- **빈 상태**: 로딩 중(`builds == null`)엔 아무것도 안 보이고, 빌드 없음 "빌드를 완료하면…" / 필터 결과 없음 "조건에 맞는 빌드가 없어요"(caption tertiary, 위 24).
- **누르기** → `router.push(StackRoute.Build(id))`, **길게** → A-14 `ConfirmDeleteBuild`. 처음 열 때 `store.load()`.
- **확인**: `make build` 통과. 사용자 확인 + 세그먼트 모양이 RN(iOS 세그먼트)과 어울리는지.
