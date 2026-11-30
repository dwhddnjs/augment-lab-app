---
id: A-22
title: 빌드 상세
wave: W2
status: done
depends: A-04a, A-06a, A-11, A-12b, A-13
owns: native/android/app/src/main/java/com/augmentlab/feature/builddetail/
spec: home-builds.md §4, design-system.md §3.8, storage.md §6, android-mapping.md
rn: src/features/builds/screens/build-detail-screen.tsx, src/features/builds/components/{build-augment-list,build-champion-header,build-item-row}.tsx, src/lib/review.ts
ios: docs/migration/ios/I-22-build-detail.md
---

# A-22 빌드 상세

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
빌드 상세 화면과 리뷰 요청을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] 배너: 높이 보간, 당기면 확대, 그라데이션 6단
- [x] 투명 헤더 → glass 배경·제목 페이드(124.2~220.8)
- [x] 시트: 겹침 24, 모서리 24, 구성 5블록
- [x] 휴지통(확인 → 삭제 완료 → 뒤로)
- [x] `saved`면 1초 뒤 리뷰 요청(조건 3개, 평생 1회)
- [x] 없는 빌드 안내

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-22` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 스크롤 접힘·확대가 RN과 같은 속도로 따라온다
- [ ] 전환 증강에 '전환:' 접두사
- [ ] 삭제 후 목록에서 사라진다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-22-build-detail.md`
- iOS 승격 후보:
  - 리뷰 키 `review:requested`는 `UserDefaultsStore()`(설정과 같은 저장소)에 둔다. I-04c 이관이 이 키를 같은 곳으로 옮기는지 확인 필요(storage.md §1 표엔 백업 제외 키로만 나온다).
  - 스텁 계약 밖 의존: 화면이 `Router`(I-06a) 환경을 쓰므로 I-06a(#93)도 쌓았다 → `depends`에 I-06a 추가 후보.
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-01 빌드 상세 가로 넘침·히어로 상태바: 빌드 상세 본문이 화면보다 넓게 잡혀 카드 오른쪽이 잘린다(4가지 설정 모두). 히어로 위 상태바 글자가 라이트에서 검다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 리뷰 키 `review:requested`는 설정 저장소(`SharedPreferencesStore`)에 둔다 — 화면에서 새로 만든다(MainActivity와 같은 파일). A-04c 이관이 RN의 이 키를 같은 곳으로 옮기는지 확인 필요(백업 제외 키).

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-22 완료
- **`BuildDetailScreen(id, saved)`**: 빌드를 처음 한 번 `store.get(id)`로 읽어 둔다(삭제 후 뒤로 가는 동안 "없음" 깜빡임 방지). 없으면 cards-outline 56 + "빌드를 찾을 수 없어요"(뒤로 버튼만).
- **배너**: 스플래시 Crop, 높이 = 스크롤 [0, 276] → [300, 0], `surface.base` 6단 그라데이션(00/00/14/40/A6/FF @ 0/0.5/0.68/0.82/0.93/1). **당기면 확대**: Android는 음수 스크롤이 없어 `NestedScrollConnection`으로 맨 위에서 아래로 끈 양의 절반을 +140까지 배너에 더하고, 놓으면(fling 직전/스크롤 끝) 0으로 돌아온다.
- **투명 헤더**(셸은 그리지 않는다): 상태바 인셋 + 56. 뒤로(accent 화살표) · 가운데 제목 17/28/600 · 휴지통(MCI 22 danger, 눌림 0.6). 배경 `GlassSurface`와 제목이 스크롤 [124.2, 220.8]에서 페이드인. 히어로가 보이는 동안 상태바 아이콘은 라이트 모드에서도 흰색(I-41-01), 다 덮이면 테마 색, 나가면 되돌린다.
- **시트**: 배너와 24 겹침, 위 모서리 24, 위·좌·우 hairline `border.subtle`(아래 변 없음 — 직접 path), 패딩 위 24·좌우 16, gap 32. 5블록: 챔피언 헤더(64 아이콘 accent 1.5 · 이름 800 · 칭호 · 역할 칩 · 날짜 "2026. 11. 27."/"11/27/2026") → `HeadlinerSummary` → 증강(`DetailCardRow` + `AugmentTile` 56, 이름 `displayName`(전환이면 "전환: "), 설명 `cleanAugmentDescription`) → 아이템(그룹 카드, 40 타일, 이름·`formatItemStats` accent 600·효과 설명, 행 사이 `surface.base` 1px 홈) → 합산 스탯(`ItemStatPanel`). 아래 240 여백.
- **삭제**: 휴지통 → `AlertDialog` → `store.remove` → `router.back()`.
- **리뷰**: `saved`면 1초 뒤(화면을 떠나면 취소) — 요청한 적 없음 → 빌드 2개 이상 → Play `requestReviewFlow` 성공이면 키를 먼저 기록하고 `launchReviewFlow`. 오류는 전부 삼킨다.
- **확인**: `make build` 통과. 사용자 확인 3줄 + 당겨서 확대, 상태바 흰 글자(라이트), 드래프트 저장 직후(2개째) 리뷰 창.
