---
id: A-40
title: 드래프트 흐름 통합
wave: W3
status: todo
depends: A-23, A-25b, A-28, A-29d
owns: (직렬 — 이 작업 중에는 다른 Android 작업을 돌리지 않는다)
spec: app-shell.md §3, android-mapping.md
rn: docs/verification/2026-11-21-드래프트-회전-전환.md
ios: docs/migration/ios/I-40-draft-flow-integration.md
---

# A-40 드래프트 흐름 통합

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
진입·쌓기·저장·나가기 전체 흐름을 실제 화면으로 맞춘다. RN 검증 문서의 표를 그대로 다시 채운다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] RN 검증 문서의 경로 표 10개를 네이티브로 재현할 수 있게 정리(사용자 측정용)
- [ ] 사용자가 찾은 흔들림·빈 화면을 고친다(App/Draft 중심) — 사용자 허용으로 fd가 시뮬레이터에서 직접 재고 고침(아래 측정 결과)
- [ ] RN에만 있던 우회(홈 스택 재생성 등)가 필요 없는지 결론을 기록

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] RN 검증 문서의 10개 경로를 전부 통과한다
- [ ] 가로 홈 노출 시간이 RN(0.5초)보다 같거나 짧다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-40-draft-flow-integration.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
