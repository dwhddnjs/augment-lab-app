---
id: A-33
title: 데이터 관리
wave: W2
status: todo
depends: A-04b, A-06a, A-15
owns: native/android/app/src/main/java/com/augmentlab/feature/datamanage/
spec: mypage.md §2, storage.md §3, android-mapping.md
rn: src/features/mypage/screens/data-manage-screen.tsx, src/lib/backup.ts
ios: docs/migration/ios/I-33-data-manage.md
---

# A-33 데이터 관리

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
백업·복원·초기화 UI를 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] 백업: 캐시 폴더에 쓰기 → 공유 시트
- [ ] 복원: fileImporter(필터 없음) → parse → 개수 확인 → 적용 → 다시 불러오기, 오류 코드별 알림
- [ ] 초기화(destructive 확인)
- [ ] busy 가드(적용 끝까지)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-33` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] RN 1.6.2에서 만든 .alab 파일이 네이티브 앱에서 복원된다
- [ ] 네이티브에서 만든 .alab이 RN 앱에서도 복원된다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-33-data-manage.md`
- iOS 승격 후보:
  - Router(I-06a)가 `BackupStorage`를 함께 들고 환경으로 넘기면 화면이 저장소 위치를 몰라도 된다(지금은 기본 위치를 화면에서 다시 만든다).
- iOS 검수(I-41) 뒤에 고친 것 — 처음부터 반영한다:
  - I-41-04 마이페이지·데이터 관리 행: 행 오른쪽 값(앱 버전·패치)과 쉐브론이 RN보다 흐리다(RN은 값 흰색·쉐브론 밝음). 테마·언어 행은 행 오른쪽 값만 눌러야 메뉴가 열린다(RN은 행 전체). 데이터 관리 제목이 RN은 가운데, 네이티브는 왼쪽.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
