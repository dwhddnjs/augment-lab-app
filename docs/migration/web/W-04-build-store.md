---
id: W-04
title: 빌드 저장소 + .alab 백업
wave: W0
status: todo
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
- [ ] `parseBackup` 검증 순서·실패 코드(storage.md §3.2) + 실제 iOS·Android `.alab` fixture 테스트

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-04` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 앱에서 내보낸 `.alab`을 웹에서 복원하면 빌드가 그대로 보인다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
