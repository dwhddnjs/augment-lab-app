---
id: S-50
title: 첫 배포·첫 발행·스토어 준비
wave: S3
status: todo
depends: S-09, S-10, S-11, I-71, I-72, I-73, A-71, A-72, A-73, W-71, W-72
owns: (직렬)
spec: docs/server/setup-accounts.md, docs/server/deploy.md
---

# S-50 첫 배포·첫 발행·스토어 준비

> 직렬 작업. 사용자와 함께 한다(콘솔·계정 작업이 많다). 이 동안 다른 S·X-7x 작업을 돌리지 않는다.

## 목표
서버를 실제로 띄우고, 밀린 패치 데이터를 첫 발행하고, 앱 업데이트를 스토어에 낸다. 이 뒤로 패치는 앱 출시 없이 갱신된다.

## 체크리스트
- [ ] 사용자: `setup-accounts.md` §1~§6(Oracle·DuckDNS·Gmail·구글·애플·GitHub)
- [ ] VM 설정(`deploy/README.md` 런북) → 첫 서버 배포(CD) → `/healthz`
- [ ] 백업 1회 + 복원 리허설
- [ ] 첫 데이터 PR — 밀린 패치(16.16.1 → 최신) 반영, 스냅샷 테스트·증강 설명 손보기, 검수 페이지(`augment-check`) → main 머지 → 발행 확인(`manifest.json`)
- [ ] 다음 해 패치 일정이 나왔으면 `patch-schedule.json`에 추가
- [x] 승격 후보 모아 반영(각 작업 파일의 승격 후보 절), 웹 README §배포 "수동 배포 금지", CLAUDE.md 갱신
- [ ] 개인정보처리방침(이메일 수집·계정 삭제·보관 기간), App Store 개인정보·Play 데이터 보안, 계정 삭제 웹 경로 URL
- [ ] 앱 버전 올려 출시(iOS·Android RELEASE.md)

## 완료 기준
- [ ] `docs/plans/2026-12-09-서버-구축.md` §7 검증 1~5
- [ ] 진행 기록 → PR → 머지

## 사용자 확인
- [ ] 웹에서 빌드 저장 → 폰 앱에서 보임 / 앱에서 삭제 → 웹에서 사라짐
- [ ] 새 데이터 발행 뒤 앱 재시작 — 깜빡임·설치 화면 없음
- [ ] 비행기 모드에서 저장 → 복귀 후 다른 기기에 보임

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help (콘솔 없는 부분만, 브랜치 `infra/server-promote`, PR #310)
- 승격 후보(서버 트랙) 반영: api.md 503 `not_configured` · 서버 README `aliases.mts`·PGlite 한 줄 · `prisma` → dependencies + Dockerfile `npm prune --omit=dev`(로컬에서 prune 뒤 `prisma --version`·`node dist/main.js`가 env 검증까지 감 = 모듈 다 있음) · 웹 README §배포 "손 배포 금지" · setup-accounts §6 `DEPLOY_KNOWN_HOSTS`·Variable `API_URL`·`DEPLOY_HOST` 형식 · deploy 런북 "deploy/ 바뀌면 VM에서 git pull" · Android `LocalSyncService` + 로그아웃 전 `flush()`(A-71) · 웹 로그아웃 아이콘 MCI 표로(W-71). Google 로고는 앱에도 없는 에셋이라 보류.
- CLAUDE.md: `aliases.mts`, PGlite, "배포는 main 머지로만".
- 개인정보처리방침: 초안 `docs/server/privacy-draft.md`(ko·en 바뀌는 절, [확인] = 사용자 결정: 시행일·리전·월 1회 백업 사본 보관·웹 삭제 주소·PrivacyInfo 사용자 콘텐츠). 실제 방침은 `gh-pages`라 push = 공개 → 사용자 확인 뒤 반영.
- 남은 것(사용자와): setup-accounts §1~§6, VM·첫 배포, 백업·복원 리허설, 첫 데이터 PR, 방침 게시·스토어 신고, 앱 출시.

