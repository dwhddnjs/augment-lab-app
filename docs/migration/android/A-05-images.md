---
id: A-05
title: 이미지 로딩·프리웜
wave: W0
status: todo
depends: A-01, A-02a, A-03
owns: native/android/app/src/main/java/com/augmentlab/infra/images/
spec: app-shell.md §6, design-system.md §2.8, storage.md §4(이미지 캐시), android-mapping.md
rn: src/lib/image-prewarm.ts, src/hooks/use-image-prewarm.ts, src/components/ui/remote-image.tsx, src/components/ui/augment-image.tsx
ios: docs/migration/ios/I-05-images.md
---

# A-05 이미지 로딩·프리웜

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
모든 이미지 표시와 첫 실행 프리웜을 담당한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] SDWebImage 설정: 기본 캐시 사용(기존 캐시와 이어지게), 디스크 만료 무제한
- [ ] `RemoteImage`: 로딩 배경 raised, 200ms 페이드, cover
- [ ] `AugmentImage`: 로컬 아이콘 → large → base → small → 희귀도 글리프(0.62)
- [ ] `prefetch(chain)`: URL마다 15초 타임아웃과 경쟁, 성공하면 멈춤
- [ ] `@Observable PrewarmService`
    - 체인 순서·중복 제거(Map 의미) → 현재 473개
    - 동시 작업자 12, 진행률(실패도 셈)
    - 플래그 `prewarm:done:<ver>`
    - 보충: 첫 URL 캐시 확인, `scenePhase == .active`마다 실행
- [ ] 단위 테스트가 어려운 부분은 체인 목록 생성 함수만 따로 빼서 검증한다(473개, 순서)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-05` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 첫 설치 진행률은 I-06c에서 확인한다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-05-images.md`
- iOS 승격 후보:
  - `prewarmChains(_:)`(`Infra/Images/PrewarmChains.swift`)는 AugmentCore만 쓰는 순수 함수다 → `AugmentCore/…/Images/`로 옮기고 RN 골든(473개·순서) 테스트를 상주시키기. 지금은 앱 타깃에 있어 `make test`가 돌리지 않는다(검증 방법은 진행 기록).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
