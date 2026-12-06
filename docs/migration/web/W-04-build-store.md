---
id: W-04
title: 빌드 저장소 + .alab 백업
wave: W0
status: done
depends: W-02a
owns: web/src/core/storage/, web/src/core/backup/, web/src/infra/storage/
spec: storage.md §1·§2·§3
rn: src/lib/{build-storage,backup-format,backup}.ts
app: I-04a, I-04b
---

# W-04 빌드 저장소 + .alab 백업

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
빌드 저장과 `.alab` 백업을 앱과 바이트 단위로 같게 만든다.

## 체크리스트
- [x] `builds:v1` 읽기·쓰기 — readFailed, 실패 시 롤백, 쓰기 전 재읽기, `storage` 이벤트 재로드(멀티탭)
- [x] `parseBuilds` 거부 케이스 테스트
- [x] `.alab` 내보내기 — RN 바이트 골든, 파일명 `augment-lab-YYYY-MM-DD.alab`(로컬 날짜), Blob 다운로드
- [x] `parseBackup` 검증 순서·실패 코드(storage.md §3.2) + 실제 iOS·Android `.alab` fixture 테스트

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-04` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 앱에서 내보낸 `.alab`을 웹에서 복원하면 빌드가 그대로 보인다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 한 일
- `core/storage/builds.ts` — `SavedBuild`·`NewBuild`·`GameMode`, `BUILDS_KEY`, `parseBuilds`(항목 단위 거름, classic/없음→aram, arena·모르는 모드 제거, 모르는 필드 보존, 빈 선택 필드는 키째 뺌), `sortBuildsDesc`, `generateBuildId`. 헤드라이너는 W-02a `parseBuildHeadliner` 재사용.
- `infra/storage/build-store.ts` — kv 위 동기 저장소. readFailed → 쓰기 거부(`build storage unreadable`), 캐시 먼저 갱신 → 쓰기 실패면 롤백·알림·던짐, **쓰기 전 항상 재읽기**, 첫 구독자부터 `storage` 이벤트로 재로드(마지막 구독 해제 시 뗌).
- `core/backup/backup.ts` — `BACKUP_KEYS`, `serializeBackup`(RN 바이트 골든, data는 키 순서 고정), `backupFileName`(로컬 날짜), `parseBackup`(§3.2 순서, `BackupError.code`).
- `infra/storage/backup.ts` — `exportBackupText`·`downloadBackup`(Blob, `application/octet-stream`)·`readBackupFile(File)`·`applyBackup`(쓰기 → 지우기 → 빌드·설정 재로드)·`resetAllData`.
- fixture `core/backup/fixtures/{ios,android}.alab` — 앱 코드로 직접 뽑았다: iOS는 스크래치 SwiftPM이 AugmentCore `BuildStore.save → BackupStorage.exportText`, Android는 임시 JVM 테스트(실행 뒤 삭제)로 core `BuildStore.save → BackupStorage.exportText`. 헤드라이너(펜타킬·HEARTSTEEL)·전환·커스텀·6아이템 포함. Android 파일은 웹이 다시 내보내도 바이트가 같다.

### 공개 API
- `core/storage/builds.ts`: `SavedBuild`, `NewBuild`(= id·createdAt 뺀 것), `BUILDS_KEY`, `parseBuilds(raw)`, `sortBuildsDesc`, `generateBuildId`
- `infra/storage/build-store.ts`: `useBuilds(): SavedBuild[] | null`(서버·hydration 중 null), `listBuilds()`, `getBuild(id)`, `saveBuild(input: NewBuild): SavedBuild`(실패 시 던짐), `removeBuild(id)`(실패 시 던짐), `reloadBuilds()`, `buildStore`, `createBuildStore(kv, now?, random?)`
- `core/backup/backup.ts`: `BACKUP_KEYS`, `BackupFile`, `BackupError`(`.code`: not-json·not-object·not-augment-lab·unsupported-version·no-data·builds-corrupt), `serializeBackup`, `backupFileName(date)`, `parseBackup(text)`
- `infra/storage/backup.ts`: `downloadBackup(now?)`, `exportBackupText(now?)`, `readBackupFile(file: Blob): Promise<BackupFile>`(던짐 = BackupError), `applyBackup(file)`, `resetAllData()`. 확인창 개수는 `parseBuilds(file.data['builds:v1']).length`

### 주의점
- 전부 **동기**다(localStorage). 저장·삭제·적용은 실패하면 던진다 — 호출부(W-21·W-22·W-25b·W-29d·W-33)가 try/catch로 실패 문구를 띄운다.
- `applyBackup`·`resetAllData`는 W-03 `reloadSettings()`를 불러 테마·언어도 다시 맞춘다. 로케일은 경로가 이기므로 복원된 `locale:v1`로 경로를 옮길지는 W-33이 정한다.
- 프리렌더(서버)에선 kv가 실패하므로 `listBuilds()`는 빈 목록 + readFailed. 화면은 `useBuilds()`(서버 null)를 쓴다.
- `readBackupFile`엔 `<input type="file">`(accept 없음 — 앱과 같이 형식 필터 없음)이 준 File을 넘긴다.

### 사용자가 볼 것
- 앱에서 내보낸 `.alab`을 웹(W-33 데이터 관리 화면이 붙은 뒤)에서 복원하면 빌드가 그대로 보이는지.
