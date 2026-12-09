---
id: S-50
title: 첫 배포·첫 발행·스토어 준비
wave: S3
status: doing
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
- [ ] 첫 데이터 PR — 밀린 패치(16.16.1 → 최신) 반영, 스냅샷 테스트·증강 설명 손보기, 검수 페이지(`augment-check`) → main 머지 → 발행 확인(`manifest.json`) — dev까지 반영(16.24.1), main 머지·발행 확인 남음
- [ ] 다음 해 패치 일정이 나왔으면 `patch-schedule.json`에 추가
- [x] 승격 후보 모아 반영(각 작업 파일의 승격 후보 절), 웹 README §배포 "수동 배포 금지", CLAUDE.md 갱신
- [ ] 개인정보처리방침(이메일 수집·계정 삭제·보관 기간) — 개정안 PR #311(gh-pages, 시행일 채워 출시 7일 전 머지), App Store 개인정보·Play 데이터 보안(사용자 — 답안은 iOS·Android `RELEASE.md` §7), 계정 삭제 웹 경로 URL = `https://augmentlab.pages.dev/mypage`(en `/en/mypage`)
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

### 2026-12-09 · 콘솔 없이 되는 것 먼저(PR: 이 브랜치)
- 승격 후보 반영: Android `LocalSyncService`(로그아웃 전 `flush()`, A-71) · 웹 아이콘 표에 `logout`·`rectangle.portrait.and.arrow.right`(W-71, 직접 그린 SVG 삭제) · api.md 503 `not_configured`(S-01) · server README `aliases.mts`·`PG_ADMIN_URL`(S-01) · prisma를 dependencies로 + Dockerfile `npm prune --omit=dev`(S-07, lock은 npm 10 lock에서 dev 표시만 고침 — npm 10 `ci` 확인) · 웹 README "수동 배포 금지"·setup-accounts §6 `DEPLOY_KNOWN_HOSTS`·`API_URL`·deploy 런북 "deploy/ 바뀌면 VM git pull"(S-09). W-71의 Google 로고는 앱(iOS·Android)에도 없어 넣지 않음.
- **개인정보 누출 막음**: 세션 리플레이가 `maskAllTextInputs = false`라 로그인 시트의 이메일·코드, 마이페이지 이메일이 녹화될 수 있었다 → iOS·Android `analyticsPrivate()`(PostHog `postHogMask` + 보이는 동안 Sentry `beforeCaptureScreenshot` false). 로그인 시트 전체·이메일 행에 붙임.
- **보관 기간 지킴**: 만료된 이메일 코드(가입 안 한 사람의 이메일)와 다시 안 쓰인 만료 세션이 DB에 영영 남았다 → 코드 발송 때 만료 코드 전체, 로그인 때 만료 세션 전체 삭제(통합 테스트 2개).
- 개인정보처리방침 개정안(ko·en): PR #311 → gh-pages. 시행일·공지일 `2026-MM-DD`를 출시 7일 전에 채워 머지.
- 확인: 서버 typecheck·단위 40·통합 68(PGlite), 웹 vitest 350, `make -C native/ios build`·`make -C native/android build` 통과. 시뮬레이터 확인은 안 함(리플레이 가림은 출시 빌드에서만 동작 — 출시 후 PostHog 리플레이에서 로그인 시트가 가려졌는지 사용자가 본다).
- 남은 것: 사용자 콘솔 작업(setup-accounts §1~§6 — 지금 GitHub에 Secrets·`production` 환경 없음) → VM·첫 배포 → 백업 리허설 → 첫 데이터 PR(16.16.1 → 16.24.1, 8패치 밀림) → 스토어 개인정보 항목 → 앱 출시. `patch-schedule.json`은 2027년 일정 아직 없음(12-09 확인).

### 2026-12-09 · 첫 데이터 PR(16.16.1 → 16.24.1, 패치 26.24)
- `node scripts/data-watch/sync.ts --all`(크론과 같은 경로)로 수집 → 손볼 것 처리:
  - 새 챔피언 로크(Locke) → 색인 페이지 173×2(head.test·prerender-pages·check-dist 주석)
  - 방출 역장(surge-field)이 KIWI 풀에 들어옴 → 칼바람 234. `check-augment-data` EXPECTED·커스텀 드래프트 골든(웹·iOS 개수·해시) 갱신. 26.24에서 "소환사 주문으로 교체"로 리워크 → 위키 SpellData 수치로 ko·en 설명 새로 씀(카드 ko 6줄·en 5줄)
  - 폭풍갈퀴 id `3097` → `3095`(이름·가격 같음, 공속 0.2 → 0.25) → `aram-item-ids.json` + 세 플랫폼 `ITEM_ID_ALIASES`(옛 빌드도 읽힘, 테스트 각 1줄)
  - 나머지 수치 차이 4건(슬라임 타임 등)은 위키와 숫자 순서만 다름 — 그대로
- 확인: 웹 vitest 350·`run build`(check-dist 838장, data-release 15개 patch 26.24), iOS test 115·build, Android test·build.
- 주의: 이 데이터는 main 머지 → `deploy-web.yml`이 돌아야 `/data/v1/`로 발행된다(지금 Secrets 없음). 원격 데이터는 **이 코드가 들어간 앱**만 받는다 — `ITEM_ID_ALIASES`는 코드라서 옛 앱이 원격 데이터만 받으면 옛 빌드의 폭풍갈퀴가 빈칸.


### 2026-12-09 · 스토어 개인정보 답안
- iOS `PrivacyInfo.xcprivacy`에 기타 사용자 콘텐츠(동기화 빌드, 연결됨·앱 기능) 추가 — 이메일·사용자 ID는 I-70에서 이미 있음.
- 콘솔에 그대로 옮길 표: iOS `RELEASE.md` §7(앱 개인정보 라벨), Android `RELEASE.md` §7(데이터 보안 — "계정·로그인 없음"이던 표를 이메일·사용자 ID·빌드·계정 삭제 URL로 고침). setup-accounts §7은 두 표를 가리킨다.
- 분석(PostHog·Sentry)은 계정 ID를 받지 않아 "사용자와 연결 안 됨" 그대로.

### 2026-12-10 · Oracle 계정·네트워크·백업 버킷(VM은 자리 대기)
- 홈 리전 **오사카 `ap-osaka-1`**(신규 무료 가입에 한국 리전 없음, AD 1개). 무료 계정 유지 — PAYG 업그레이드는 3일 안에 A1이 안 잡히면 재검토. 문서의 춘천·서울 표기·`.env.example` 백업 리전을 오사카로.
- VCN `augmentlab-vcn`(VCN 마법사 — 인스턴스 화면의 "새 VCN"은 공인 IP 스위치가 잠긴다), 기본 보안 목록에 TCP 80·443.
- A1 `VM.Standard.A1.Flex`는 2 OCPU·1 OCPU 모두 "Out of host capacity" → 사용자 맥에서 OCI CLI 재시도 스크립트(2 OCPU → 3분 → 1 OCPU → 2분, 이름 `augmentlab-api`가 생기면 멈춤). 시도 간격 1분이면 `TooManyRequests`.
- DuckDNS `augmentlab-api.duckdns.org` — 만들 때 접속한 PC의 IP(=집 IP)가 들어간다 → VM IP 전까지 `127.0.0.1`.
- 백업 버킷 `augmentlab-backup`(비공개) + 수명 주기 `daily/` 7일·`weekly/` 28일. 수명 주기는 서비스 권한이 있어야 걸린다 → IAM 정책 `augmentlab-backup-lifecycle`: `Allow service objectstorage-ap-osaka-1 to manage object-family in tenancy where target.bucket.name='augmentlab-backup'`(런북 §4에 없던 단계). Customer Secret Key는 만든 뒤 몇 분 지나야 S3 서명이 통한다.
- VM `.env` 값(비밀값 포함)은 사용자 맥에만 모아 둠. 남은 것: VM 확보 → 런북 §1, Gmail·구글·애플·GitHub 콘솔.

### 2026-12-10 · Gmail·구글·애플·GitHub 콘솔(VM은 여전히 자리 대기)
- 발신 Gmail은 전용 계정(앱 비밀번호, SMTP NOOP 확인). 구글 OAuth는 그 계정 소유 프로젝트 `augmentlab` — 웹 클라이언트, 리디렉션 `https://augmentlab-api.duckdns.org/v1/auth/google/callback`, 앱 게시 상태 Production(기본 범위만이라 검증 불필요).
- 애플: `com.augmentlab`에 Sign in with Apple(기본 App ID), 키 1개(Sign in with Apple), 이메일 소스에 발신 Gmail(SPF 통과). 웹엔 애플 로그인이 없어 Services ID는 만들지 않음.
- GitHub: `production` 환경(배포 브랜치 `main`), Variable `API_URL`, Secrets `CLOUDFLARE_API_TOKEN`(이 계정 Pages 편집만)·`CLOUDFLARE_ACCOUNT_ID`, 저장소 Secret `DATA_BOT_TOKEN`(fine-grained, 이 저장소만, 2027-12-09 만료 — 그 전에 갱신), Allow auto-merge.
- main 보호 필수 체크는 **3개**(`android`·`ios`·`web`) — `server`는 데이터 PR에 안 돌아서 뺐다(S-08 주의점). `setup-accounts.md` §6 고침.
- 남은 것: VM 확보 → 런북 §1·첫 배포 → `DEPLOY_SSH_KEY`·`DEPLOY_HOST`·`DEPLOY_KNOWN_HOSTS`, UptimeRobot·healthchecks.io.
