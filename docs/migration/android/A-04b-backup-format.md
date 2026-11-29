---
id: A-04b
title: 백업 형식
wave: W0
status: todo
depends: A-04a
owns: native/android/app/src/main/java/com/augmentlab/core/backup/, native/android/app/src/test/java/com/augmentlab/core/backup/
spec: storage.md §3, android-mapping.md
rn: src/lib/backup.ts, src/lib/backup-format.ts, scripts/check-backup.ts
ios: docs/migration/ios/I-04b-backup-format.md
---

# A-04b 백업 형식

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
.alab 백업·복원·초기화의 순수 로직을 옮긴다. UI는 I-33.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [ ] 직렬화(2칸 들여쓰기), 내보낼 때 정리된 빌드 목록으로 교체
- [ ] 파일 이름 = 로컬 날짜 `augment-lab-YYYY-MM-DD.alab`
- [ ] `parseBackup` 검증 7단계 + 오류 코드 enum
- [ ] 적용(파일 키 쓰기 → 빠진 키 지우기 → 저장소 다시 불러오기), 초기화
- [ ] 테스트: `check-backup.ts` 항목 전부

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `make -C native/android test` 통과
- [ ] `bash docs/migration/status.sh diff A-04b` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-04b-backup-format.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
