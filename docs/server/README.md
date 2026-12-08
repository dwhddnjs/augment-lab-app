# 증강연구소 서버 — 한눈에 보기

프론트엔드 개발자가 읽는다고 생각하고 썼다. 처음 보는 말은 아래 **용어 사전**에 있다.

## 무엇을 만들었나 (한 문단)

웹·iOS·Android가 지금은 각자 기기 안에만 빌드를 저장한다. 이제 **계정 하나**(이메일 코드·구글·iOS는 애플)로 로그인하면 세 곳의 빌드가 같아진다. 그리고 패치 때마다 앱을 다시 출시하던 게임 데이터를, **웹 배포가 같이 올려 두고 앱이 받아 가는** 방식으로 바꿔 심사 없이 갱신한다. 서버는 0원으로 운영한다(Oracle Cloud 무료 VM).

## 문서 지도

| 문서 | 읽으면 알 수 있는 것 |
|---|---|
| [architecture.md](architecture.md) | 전체 그림, 요청이 어디로 가는지, 왜 이렇게 나눴는지 |
| [database.md](database.md) | 테이블 6개와 관계(ERD), 각 칸이 왜 있는지 |
| [deploy.md](deploy.md) | 어디에 띄우나(Oracle vs 집 PC 전기세), Docker가 왜 필요한가, 운영·백업 |
| [cicd.md](cicd.md) | CI/CD가 뭔지, 우리 워크플로 8개, 패치 일정 크론 |
| [decisions.md](decisions.md) | 왜 NestJS인지(Rust는?), 왜 게임 데이터는 서버가 아니라 CDN인지 등 결정 기록 |
| [setup-accounts.md](setup-accounts.md) | 사용자가 직접 해야 하는 콘솔·계정 작업, 화면 순서대로 |

그림으로 한 장에 보려면 설계 설명서 Artifact(비공개): https://claude.ai/artifact/GBuRwZNs1M7VrxCSrAuU83

개발 규칙(어떤 세션이 어떤 파일을 고치나)은 `docs/migration/server/README.md`, 정확한 계약(API·동기화 규칙)은 `docs/migration/spec/`에 있다. 이 폴더는 "이해하기" 용이다.

## 30초 요약 그림

```
   웹 / iOS / Android
     │            │
     │ 로그인·빌드  │ 게임 데이터(증강·챔피언·아이템·티어리스트)
     ▼            ▼
  우리 서버       Cloudflare CDN (웹 배포에 같이 올림, 무료)
  (Oracle 무료 VM)
  NestJS + PostgreSQL
```
- **사람마다 다른 것**(계정·빌드) → 우리 서버
- **모두에게 같은 것**(게임 데이터·이미지) → CDN

## 용어 사전

| 말 | 뜻 (프론트 비유) |
|---|---|
| 서버 / API | 앱·웹이 `fetch`로 부르는 상대. 우리 건 `https://<이름>.duckdns.org/v1/...` |
| NestJS | Node.js 서버 프레임워크. Angular처럼 모듈·의존성 주입(DI)으로 구조를 강제해 준다 |
| PostgreSQL(Postgres) | 데이터베이스. 엑셀 시트(테이블) 여러 장을 관계로 묶어 저장 |
| Prisma | DB를 TypeScript 객체처럼 다루게 해 주는 도구(ORM). `schema.prisma` 한 파일이 ERD 역할 |
| ERD | 테이블과 테이블 사이 관계를 그린 그림 |
| 마이그레이션 | DB 구조 변경 이력. git 커밋처럼 순서대로 쌓인다 |
| 트랜잭션 | "전부 되거나 전부 안 되거나". 중간에 실패하면 처음으로 되돌린다 |
| 세션 토큰 | 로그인하면 받는 긴 무작위 문자열. 매 요청 `Authorization: Bearer <토큰>`으로 "나야"를 증명 |
| OTP | 메일로 받는 6자리 일회용 코드 |
| OAuth / PKCE | 구글 로그인 표준 절차 / 그 중간에 누가 코드를 가로채도 못 쓰게 하는 비밀 짝맞추기 |
| CDN | 전 세계에 파일 복사본을 깔아 두고 가까운 곳에서 주는 서비스(Cloudflare) |
| Docker / 컨테이너 | "앱 + 실행 환경"을 통째로 담은 상자. 어느 컴퓨터에서든 똑같이 돈다 |
| docker compose | 상자 여러 개(서버·DB·웹서버)를 한 파일로 같이 띄우는 도구 |
| Caddy | 앞단 웹서버. HTTPS 인증서를 자동으로 받아 오고 요청을 API로 넘긴다 |
| DuckDNS | 무료 서브도메인(`<이름>.duckdns.org`). 도메인을 사지 않고 HTTPS 주소를 얻는다 |
| VM | 클라우드에 빌린 가상 컴퓨터 한 대 |
| CI | PR마다 로봇이 테스트를 돌려 깨진 코드를 막는 것 |
| CD | main에 합쳐지면 로봇이 자동으로 배포하는 것 |
| GitHub Actions | CI/CD 로봇. `.github/workflows/*.yml`에 할 일을 적는다. 공개 저장소는 무료 |
| 크론(cron) | 정해진 시각에 자동으로 도는 작업 |
| 동기화(sync) | 여러 기기의 데이터를 같게 맞추는 것 |
| tombstone(지운 표시) | 행을 진짜 지우지 않고 "지워졌음" 표시만 남겨 다른 기기에 삭제를 전하는 것 |
| 단위 / 통합 / e2e 테스트 | 함수 하나 / API + 진짜 DB / 띄운 서버 + 진짜 브라우저로 사람처럼 |
