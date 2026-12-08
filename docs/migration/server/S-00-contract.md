---
id: S-00
title: 서버 계약·작업 체계·설명 문서
wave: S0
status: todo
depends: 
owns: (직렬)
spec: 
---

# S-00 서버 계약·작업 체계·설명 문서

> 직렬 작업. 이 작업 동안 다른 S·X-7x 작업을 시작하지 않는다.

## 목표
서버 트랙의 계약(API·인증·동기화·데이터 발행)과 작업 파일 전부를 먼저 고정해, 이후 서버·클라이언트 작업이 서로 기다리지 않고 병렬로 돌게 한다. 코드는 쓰지 않는다.

## 체크리스트
- [ ] 플랜 저장 `docs/plans/2026-12-09-서버-구축.md`
- [ ] 계약 `docs/migration/spec/{api,auth,sync,data-release}.md` + `sync-cases.json`(참조 구현으로 자기 검증), `storage.md` 키 표·`data.md` 첫 문단 갱신
- [ ] `docs/migration/server/README.md`(서버에서 다른 점·작업 표·스텁 계약)
- [ ] 작업 파일 `server/S-01~S-11·S-50`, `ios/I-70~73`, `android/A-70~73`, `web/W-70~73`
- [ ] 공용: `status.sh`(server 트랙), `usage-guard.sh` 문구, `docs/migration/README.md` 로드맵, `CLAUDE.md`, `augment-check` 스킬, `.gitignore`
- [ ] 설명서 `docs/server/`(README·architecture·database·deploy·cicd·decisions·setup-accounts)
- [ ] 설계 설명서 Artifact 발행

## 완료 기준
- [ ] `bash docs/migration/status.sh` — S-01·W-73·I-70·A-70·W-70이 시작가능
- [ ] PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
