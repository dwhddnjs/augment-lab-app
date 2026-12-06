---
id: A-04b
title: 백업 형식
wave: W0
status: done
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
- [x] 직렬화(2칸 들여쓰기), 내보낼 때 정리된 빌드 목록으로 교체
- [x] 파일 이름 = 로컬 날짜 `augment-lab-YYYY-MM-DD.alab`
- [x] `parseBackup` 검증 7단계 + 오류 코드 enum
- [x] 적용(파일 키 쓰기 → 빠진 키 지우기 → 저장소 다시 불러오기), 초기화
- [x] 테스트: `check-backup.ts` 항목 전부

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `make -C native/android test` 통과
- [x] `bash docs/migration/status.sh diff A-04b` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- (없음 — 단위 테스트로 검증)

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-04b-backup-format.md`

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · A-04b 완료
- **만든 것** (`core/backup/Backup.kt`)
  - `Backup.KEYS`·`serialize(data, exportedAt)`(RN `JSON.stringify(file, null, 2)`와 바이트 동일)·`fileName(epochMs, zone)`(로컬 날짜)·`parse(text)`(검증 7단계)
  - `BackupFile(exportedAt, data)`, `BackupError` 6코드(= RN 오류 문자열), `BackupParseException(error)`
  - `BackupStorage(buildFile, settingsStore, builds, settings)` — `exportText(nowMs)`·`apply(file)`·`reset()`
- **테스트** (`BackupTest` 8개): `check-backup.ts` 1–5 전부 + RN 골든 직렬화(제어 문자·한글·DEL·U+2028 이스케이프, tsx로 뽑음) + 적용(교체·백업 밖 키 보존·저장소 재로드)·초기화·내보내기 정리(아레나 빌드 제외·최신순). 거부 케이스는 12개(RN 7개 + 타입 경계).
- **주의점 (A-33·앱 루트가 볼 것)**
  - 빌드는 `FileKeyValueStore`, 테마·언어는 설정 저장소(SharedPreferences)라 `BackupStorage`가 키별로 나눠 쓴다. 앱 루트의 **같은** `BuildStore`·`AppSettings` 인스턴스를 넘길 것(그래야 복원 뒤 화면이 바로 바뀐다).
  - 내보내기 빌드 정리는 RN `listBuilds()` 캐시 대신 방금 읽은 원문을 같은 규칙(parse → 정렬)으로 정리한다(iOS와 같다).
  - 파일 쓰기(`ACTION_CREATE_DOCUMENT`)·파일 선택(`ACTION_OPEN_DOCUMENT`)은 A-33 몫. 이름은 `Backup.fileName(System.currentTimeMillis())`.
  - `apply`·`reset`은 저장소 쓰기 실패 시 예외를 그대로 던진다 → 화면이 실패 문구.
