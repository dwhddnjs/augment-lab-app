---
id: A-22
title: 빌드 상세
wave: W2
status: todo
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
- [ ] 배너: 높이 보간, 당기면 확대, 그라데이션 6단
- [ ] 투명 헤더 → glass 배경·제목 페이드(124.2~220.8)
- [ ] 시트: 겹침 24, 모서리 24, 구성 5블록
- [ ] 휴지통(확인 → 삭제 완료 → 뒤로)
- [ ] `saved`면 1초 뒤 리뷰 요청(조건 3개, 평생 1회)
- [ ] 없는 빌드 안내

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-22` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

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

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
