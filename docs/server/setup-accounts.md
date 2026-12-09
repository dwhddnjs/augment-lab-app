# 사용자가 직접 해야 하는 것 — 콘솔·계정 작업

Claude가 대신할 수 없는 가입·결제 수단·콘솔 설정이다. 해당 작업 파일이 필요한 시점에 알려 준다. 끝낸 값은 **비밀값이면 VM의 `deploy/.env`나 GitHub Secrets에만** 넣고, 채팅·커밋에 붙여 넣지 않는다.

| # | 무엇 | 필요한 작업 | 비밀값 |
|---|---|---|---|
| 1 | Oracle Cloud | S-07 확인·S-50 | VM SSH 키(내 맥) |
| 2 | DuckDNS | S-07·S-50 | DuckDNS 토큰(VM) |
| 3 | 전용 Gmail | S-03 첫 줄 | 앱 비밀번호(VM·로컬 `server/.env`) |
| 4 | Google Cloud OAuth | S-04 확인·S-50 | 클라이언트 시크릿(VM) |
| 5 | Apple Developer | S-05·I-71·S-50 | .p8 키(VM) |
| 6 | GitHub 설정 | S-08·S-09·S-10 | SSH 배포 키·Cloudflare 토큰·PAT(Secrets) |
| 7 | 개인정보·스토어 | S-50 | – |
| 8 | 앱 출시 | S-50 | – |
| 9 | 1년에 한 번 | – | – |

## 1. Oracle Cloud
1. oracle.com/cloud/free 가입(카드 인증 — 무료 한도 안에서는 청구 없음), 홈 리전은 나중에 못 바꾼다. 2026-12 신규 무료 가입엔 한국 리전이 없어 **오사카(`ap-osaka-1`)**로 정했다(AD 1개). 한국·해외 사용자 모두 지연은 체감 없음 — 서버엔 로그인·동기화만 오고 웹·데이터는 Cloudflare.
2. 결제 → **Upgrade to Pay As You Go**. 그다음 **예산(Budget) 1원 알림**을 이메일로.
3. Compute → Instance 만들기: 이미지 Ubuntu 24.04, Shape `VM.Standard.A1.Flex` 2 OCPU·12GB, 부트 볼륨 100GB, SSH 공개 키 붙여 넣기.
   - "Out of capacity"가 나오면 몇 시간 뒤 다시. 며칠 계속이면 플랜 B(집 PC).
4. VCN의 Security List에 TCP 80·443 들어오기 허용(22는 기본). VM 안의 iptables는 런북(`deploy/README.md`)대로.
5. Storage → Object Storage 버킷 하나(백업용) + S3 호환 키(Customer Secret Key).

## 2. DuckDNS
1. duckdns.org에 GitHub 계정으로 로그인 → 서브도메인 하나(예: `augmentlab-api`) → IP에 VM 공인 IP.
2. 토큰을 VM `.env`에(IP 자동 갱신 cron이 쓴다).

## 3. 전용 Gmail
1. 이 용도만 쓰는 새 Gmail 계정(개인 메일과 분리 — 정지돼도 개인 메일 무사).
2. 2단계 인증 켜기 → 보안 → **앱 비밀번호** 만들기(16자).
3. 계정 이름은 "증강연구소"처럼(받는 사람에게 보이는 이름).
4. 데이터센터 IP에서 처음 보내면 구글이 "새 로그인" 경고 메일을 보낼 수 있다 → "본인입니다"로 확인.

## 4. Google Cloud OAuth
1. console.cloud.google.com → 새 프로젝트 → **Google Auth Platform** → 브랜딩: 앱 이름, 지원 이메일, 홈페이지 `https://augmentlab.pages.dev`, 개인정보처리방침 URL.
2. 승인된 도메인: `augmentlab.pages.dev`(Search Console 소유 확인 끝남)와 `<이름>.duckdns.org`. 서버 주소는 Search Console에서 **HTML 파일 확인**을 고르고, 받은 파일을 VM에 두면 Caddy가 서빙한다(`deploy/README.md`).
3. 클라이언트 → **웹 애플리케이션** 1개. 승인된 리디렉션 URI: `https://<이름>.duckdns.org/v1/auth/google/callback` 하나만.
4. 범위는 기본(`openid`·`email`)만 → 별도 심사 없음.
5. 대상 → **Production으로 게시**(테스트 상태는 100명 제한).
6. 클라이언트 ID·시크릿 → VM `.env`.

## 5. Apple Developer
1. Identifiers → `com.augmentlab` → **Sign in with Apple** 켜기.
2. Keys → 새 키, Sign in with Apple 체크 → **.p8 다운로드(한 번만 받을 수 있다)** + Key ID·Team ID 메모 → VM `.env`(파일은 VM에만).
3. Services → Sign in with Apple for Email Communication → **발신 이메일에 §3의 Gmail 주소 등록**. 안 하면 "이메일 가리기" 사용자에게 코드 메일이 반송된다.

## 6. GitHub
1. Settings → Environments → `production` 만들기 → Deployment branches: `main`만. 여기에 Secrets:
   - `DEPLOY_SSH_KEY`(VM 배포 전용 키), `DEPLOY_HOST`(`호스트` 또는 `사용자@호스트`, 사용자 없으면 `ubuntu@`)
   - `DEPLOY_KNOWN_HOSTS` — 맥에서 `ssh-keyscan -t ed25519 <호스트>` 출력 그대로(없으면 첫 접속 키를 믿고 경고만)
   - 같은 환경의 **Variables**에 `API_URL` = `https://<이름>.duckdns.org` — 배포 뒤 바깥에서 `/healthz`를 본다
   - `CLOUDFLARE_API_TOKEN`(Pages 편집 권한만), `CLOUDFLARE_ACCOUNT_ID`
2. 크론용 **fine-grained PAT**: Settings(개인) → Developer settings → Fine-grained tokens → 저장소 = 이 저장소만, 권한 Contents·Pull requests·Issues = Read and write, 만료 1년 → 저장소 Secret `DATA_BOT_TOKEN`.
3. 저장소 Settings → General → **Allow auto-merge** 켜기.
4. Branches → main 보호 규칙: 필수 상태 체크 `android`·`ios`·`web`(GitHub Actions 앱), 관리자 우회 허용, 강제 푸시·삭제 금지. `server`는 넣지 않는다 — 데이터 자동 PR(`data/`만 바꿈)에선 돌지 않아 그 PR이 영원히 대기한다.

## 7. 개인정보·스토어
1. 개인정보처리방침에 추가: 수집 항목(이메일, 로그인 수단 식별자, 빌드 데이터), 목적(로그인·기기 간 동기화), 보관(탈퇴 즉시 삭제, 백업은 최대 4주 뒤 사라짐), 삭제 방법(앱·웹 마이페이지 "계정 삭제").
2. App Store Connect → 앱 개인정보: `native/ios/RELEASE.md` §7 표 그대로(이메일·사용자 ID·빌드 추가).
3. Play Console → 데이터 보안: `native/android/RELEASE.md` §7 표 그대로 + **계정 삭제 URL** `https://augmentlab.pages.dev/mypage`.

## 8. 앱 출시
로그인·동기화·원격 데이터가 들어간 버전을 한 번 출시한다(iOS·Android RELEASE.md). **그 뒤 패치부터는 출시 없이** 데이터가 갱신된다.

## 9. 1년에 한 번
라이엇이 다음 해 패치 일정을 올리면 `scripts/data-watch/patch-schedule.json`에 추가한다. 크론이 이슈로 알려 준다. Claude 세션에 "다음 해 패치 일정표 갱신해줘"라고 맡겨도 된다.
