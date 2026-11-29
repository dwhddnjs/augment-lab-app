---
id: A-41
title: 동일성 검수
wave: W3
status: todo
depends: A-20, A-21, A-22, A-30, A-31, A-32, A-33, A-40
owns: (직렬 — 이 작업 중에는 다른 Android 작업을 돌리지 않는다)
spec: spec 전체, android-mapping.md
rn: -
ios: docs/migration/ios/I-41-parity-review.md
---

# A-41 동일성 검수

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
RN 1.6.2와 네이티브를 나란히 놓고 화면마다 비교한다. 고칠 점은 `I-41-xx` 작업으로 따로 쪼갠다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] 화면 12개 × 라이트·다크 × ko·en 비교표 작성
- [ ] 차이마다 `ios/I-41-xx-<slug>.md` 작업 파일을 만든다(소유 경로 명시 → 병렬 수정 가능)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 비교표 전부 통과

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-41-parity-review.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
