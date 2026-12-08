# 아키텍처 — 무엇이 어디서 돌고, 요청이 어떻게 흐르나

## 1. 전체 그림

```
 [iOS 앱]   [Android 앱]   [웹 augmentlab.pages.dev]
    │  │        │  │          │  │
    │  └────────┼──┴──────────┼──┴──▶ ① https://augmentlab.pages.dev/data/v1/…
    │           │             │        게임 데이터 15개 + 새 증강 아이콘
    │           │             │        (Cloudflare Pages — 웹 배포에 같이 올림)
    │           │             │
    └───────────┴─────────────┴─────▶ ② https://<이름>.duckdns.org/v1/…
                                         ┌─ Oracle Cloud 무료 VM ──────────────┐
                                         │  docker compose                     │
                                         │  ┌───────┐   ┌────────┐   ┌───────┐ │
                                         │  │ Caddy │ → │ NestJS │ → │Postgres│ │
                                         │  │ HTTPS │   │  API   │   │  DB   │ │
                                         │  └───────┘   └────────┘   └───────┘ │
                                         │  (80·443만 바깥에 열림)              │
                                         └─────────────────────────────────────┘
    챔피언·아이템 이미지 ───────────────▶ ③ DDragon / CDragon (라이엇·커뮤니티 CDN, 지금 그대로)

 [GitHub Actions]
   CI   : PR → 서버·웹·iOS·Android 테스트
   크론 : 라이엇 패치일 +1·+2·+7일 → 새 데이터 PR → main 머지 → 웹 배포 = ① 갱신
   CD   : main 머지 → 서버 Docker 이미지 → SSH로 ② 배포
```

## 2. 나눈 원칙 — "사람마다 다른 건 서버, 모두에게 같은 건 CDN"

| 데이터 | 누구에게나 같은가 | 어디서 주나 | 왜 |
|---|---|---|---|
| 계정·빌드 | 사람마다 다름 | **우리 서버 ②** | 로그인 확인·저장·동기화가 필요한 유일한 것 |
| 게임 데이터 JSON | 모두 같음, 2주마다 바뀜 | **CDN ①** | 전 세계에 복사본, 서버가 꺼져도 동작, 서버 코드 0줄 |
| 챔피언·아이템·증강 이미지 | 모두 같음 | **원본 CDN ③** | 이미 전 세계에 깔려 있다. 우리 VM을 끼우면 느려지고 VM이 죽으면 이미지도 죽는다 |
| 원본에 없는 증강 아이콘 | 모두 같음 | **CDN ①** `/data/v1/img/` | 앱 업데이트 없이 아이콘 추가 |

편의점 비유: 모두가 사는 물건(게임 데이터)은 동네 편의점(CDN)에 깔아 두고, 사람마다 다른 택배(빌드)만 본사 창고(서버)에서 보낸다.

## 3. 요청 흐름

### 3.1 이메일 코드로 로그인
```
앱                         서버                           Gmail
 │ POST /v1/auth/email/start {email}
 │──────────────────────────▶ 코드 6자리 만들기, DB엔 HMAC만 저장
 │                            └────────── 메일 발송 ─────────▶ 사용자 메일함
 │◀────────── 204 ────────────│
 │ (사용자가 코드 입력)
 │ POST /v1/auth/email/verify {email, code}
 │──────────────────────────▶ 코드 확인 → 계정 찾기/만들기 → 세션 토큰 발급
 │◀── {token, user} ──────────│
 │ 토큰 보관(iOS 키체인 / Android 앱 전용 저장소 / 웹 localStorage)
```

### 3.2 구글로 로그인 (세 플랫폼 같은 길)
```
앱/웹 → 서버 /google/start → 구글 로그인 화면 → 서버 /google/callback
      → 서버가 1회용 ticket을 붙여 앱(augmentlab://auth)·웹(/mypage#ticket)으로 돌려보냄
      → 앱/웹이 ticket + 처음 만든 비밀(verifier)을 서버에 보내 세션 토큰 받음
```
SDK가 필요 없다. 구글 콘솔엔 서버 주소 하나만 등록한다.

### 3.3 빌드 동기화
```
기기: "서버와 마지막으로 맞춘 빌드 목록(synced)"을 기억
  puts = 지금 있는데 synced엔 없는 것(새로 만듦)
  dels = synced엔 있는데 지금 없는 것(지움)
POST /v1/sync {cursor, puts, dels}
  서버: 사용자 줄 잠금 → puts 저장, dels에 지운 표시 → cursor 이후 바뀐 것 돌려줌
기기: 받은 걸 빌드 저장소에 먼저 쓰고 → 그다음 synced·cursor 저장
```
언제: 빌드가 바뀌고 2초 뒤, 앱이 앞으로 나올 때(30초 지났으면), 뒤로 갈 때 못 보낸 게 있으면.

### 3.4 게임 데이터 갱신 (출시 없이)
```
라이엇 패치 → (D+1) 크론이 새 데이터 받아 PR → 사람 확인(티어리스트만이면 자동) → main 머지
  → 웹 배포가 /data/v1/manifest.json + 해시 파일 15개 발행
  → 앱: 켤 때 manifest 확인(바뀐 게 없으면 304, 수백 바이트)
        → 바뀌었으면 뒤에서 받아 검증 + 새 이미지 미리 받기
        → 다음에 앱을 새로 켤 때 갈아 끼움(지금 화면은 그대로 → 깜빡임 없음)
```

## 4. 폴더 구조

```
server/                    NestJS 앱
├── prisma/schema.prisma   DB 구조(= ERD)
├── src/
│   ├── main.ts            시작점: CORS·본문 한도·오류 형식
│   ├── app.module.ts      모듈 등록
│   ├── session/           세션 토큰·인증 가드(@UserId)
│   ├── account/           계정 연결 규칙·/me·탈퇴
│   ├── email/             이메일 코드 로그인
│   ├── oauth/google/      구글
│   ├── oauth/apple/       애플
│   ├── sync/              동기화
│   └── health/            /healthz
└── test/                  통합 테스트(진짜 Postgres)
deploy/                    운영: compose.prod.yml·Caddyfile·deploy.sh·backup.sh·런북
.github/workflows/         ci-*·deploy-*·data-sync
scripts/data-watch/        패치 일정표·크론 판단·감지
web/scripts/emit-data-release.ts   게임 데이터 발행
```

NestJS 구조 비유(React와 비교):
| NestJS | React 쪽 비슷한 것 |
|---|---|
| Module | 기능 폴더 하나(라우트 + 로직 묶음) |
| Controller | 라우트 핸들러(`/v1/sync` 같은 주소를 받는 곳) |
| Service | 커스텀 훅 안의 로직(순수하게 일만 함) |
| Guard | 라우트 보호(로그인 안 했으면 401) |
| DI(의존성 주입) | Context Provider로 서비스 인스턴스를 꽂아 주는 것 |

## 5. 장애가 나면

| 무엇이 죽나 | 사용자에게 | 회복 |
|---|---|---|
| 우리 서버 | 로그인·동기화만 잠시 안 됨. 빌드 저장·드래프트·게임 데이터는 정상(오프라인 우선) | CD가 이전 버전으로 되돌림, VM 재시작 |
| DB 디스크 | 위와 같음 | 매일 암호화 백업에서 복원(`deploy/README.md`) |
| Cloudflare | 새 데이터를 못 받음 → 받아 둔 데이터·번들로 계속 | 기다림 |
| 잘못된 데이터 발행 | 앱이 디코드 검증에서 거르거나, 크래시 2번이면 번들로 되돌아감 | `git revert` → 다시 발행 |
