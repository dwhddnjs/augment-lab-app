# API 명세 (서버 ↔ 앱·웹)

서버·iOS·Android·웹이 함께 지키는 계약. 인증 흐름의 순서는 `auth.md`, 동기화 규칙은 `sync.md`, 게임 데이터 발행은 `data-release.md`.

## 0. 공통

- **주소**: 운영 `https://<이름>.duckdns.org`. 앱은 빌드 설정(iOS Info.plist `API_URL`, Android `BuildConfig.API_URL`, 웹 `VITE_API_URL`)으로 받는다. 개발은 `http://localhost:<server dev 포트>`.
- **버전**: 경로 `/v1`. `/v1` 안에서는 **필드 추가만** 한다(빼기·이름 바꾸기·의미 바꾸기 금지). 클라이언트는 모르는 필드를 무시한다.
- **형식**: 요청·응답 본문은 JSON(`Content-Type: application/json; charset=utf-8`). 시각은 ISO-8601 UTC 문자열.
- **인증**: `Authorization: Bearer <세션 토큰>`. 쿠키는 쓰지 않는다(웹과 API가 다른 사이트라 Safari가 막는다).
- **CORS**: 허용 Origin = `https://augmentlab.pages.dev`, `https://*.augmentlab.pages.dev`(프리뷰), 개발 환경에서만 `http://localhost:*`. 허용 헤더 `Authorization, Content-Type`. 자격 증명(쿠키) 없음.
- **오류**: 2xx가 아니면 본문은 항상
  ```json
  { "error": { "code": "invalid_code" } }
  ```
  | HTTP | code | 뜻 |
  |---|---|---|
  | 400 | `bad_request` | 형식이 틀림(zod 검증 실패) |
  | 400 | `invalid_code` | 이메일 코드가 틀렸거나 만료·시도 초과 |
  | 400 | `invalid_ticket` | 구글 ticket이 없거나 만료·이미 씀·verifier 불일치 |
  | 400 | `invalid_token` | 애플 토큰 검증 실패 |
  | 401 | `unauthorized` | 토큰 없음·모름·만료 → 클라이언트는 로컬 로그아웃(빌드는 남긴다) |
  | 409 | `email_unverified` | 구글이 이메일 검증 안 됨 → 연결 거부 |
  | 413 | `too_large` | 본문 1MB 초과 |
  | 429 | `rate_limited` | 속도 제한. `Retry-After` 헤더(초) |
  | 503 | `daily_mail_limit` | 오늘 메일 한도(400통) 소진 → "구글·애플로 로그인" 안내 |
  | 503 | `not_configured` | 서버에 그 로그인 수단의 키(메일·구글·애플)가 없음 — 그 기능만 막힌다 |
  | 500 | `internal` | 서버 오류(내용은 로그에만) |
- **한도**: 본문 1MB · `puts` ≤ 200개/요청 · 빌드 하나 ≤ 8KB(JSON 직렬화 기준) · 사용자당 살아 있는 빌드 ≤ 2,000.
- **속도 제한**(IP 기준, Caddy 뒤라 `trust proxy` 1단): 전역 60회/분, `/v1/auth/*` 20회/분. 이메일별 제한은 `auth.md` §2.

## 1. 엔드포인트

### 상태
`GET /healthz` → `200 {"ok":true}` (DB 연결까지 확인). 인증 없음. 모니터링·배포 확인용.

### 이메일 코드
`POST /v1/auth/email/start`
```json
{ "email": "a@b.com", "locale": "ko" }
```
→ `204`. 이메일이 처음이어도 같다(가입 = 로그인). 이메일이 있는지 없는지 응답으로 알 수 없게 한다.

`POST /v1/auth/email/verify`
```json
{ "email": "a@b.com", "code": "123456", "platform": "ios" }
```
→ `200 Session` / `400 invalid_code`

### 구글 (서버 경유, 세 플랫폼 공통)
`GET /v1/auth/google/start?platform=ios|android|web&challenge=<base64url(sha256(verifier))>&return=<웹 전용 경로>`
→ `302` 구글 로그인 페이지. `return`은 웹에서만, `/`로 시작하는 같은 사이트 경로만 허용(예: `/en/mypage`).

`GET /v1/auth/google/callback?code&state` (구글이 부른다)
→ `302` 앱: `augmentlab://auth?ticket=<t>` / 웹: `https://augmentlab.pages.dev<return>#ticket=<t>`
→ 실패 시 같은 곳으로 `?error=<code>`(앱) / `#error=<code>`(웹).

`POST /v1/auth/ticket`
```json
{ "ticket": "…", "verifier": "…" }
```
→ `200 Session` / `400 invalid_ticket`. ticket은 1회용, 60초.

### 애플 (iOS)
`POST /v1/auth/apple`
```json
{ "identityToken": "…", "authorizationCode": "…", "rawNonce": "…" }
```
→ `200 Session` / `400 invalid_token`

### 세션·계정 (Bearer 필요)
`POST /v1/auth/logout` → `204` (이 세션만 지운다)
`GET /v1/me` → `200 {"id":"uuid","email":"a@b.com","providers":["email","google"]}`
`DELETE /v1/me` → `204` (계정·빌드·세션 전부 삭제, 애플 연결이 있으면 애플에 토큰 취소 요청)

### 동기화 (Bearer 필요) — 규칙은 `sync.md`
`POST /v1/sync`
```json
{ "cursor": 0, "puts": [ { "id": "mf3k2x1a-4h7k2p", "mode": "aram", "createdAt": "…", "…": "SavedBuild 원문 그대로" } ], "dels": ["mf3k…"] }
```
→ `200`
```json
{ "cursor": 42, "changes": [ { "id": "…", "build": { "…": "SavedBuild" } }, { "id": "…", "deleted": true } ],
  "rejected": [ { "id": "…", "code": "too_large" } ], "reset": false }
```

## 2. 모양

```
Session = { token: string, expiresAt: string, user: { id: string, email: string } }
platform = "ios" | "android" | "web"
```
- `token`은 43자 base64url(32바이트 난수). 클라이언트는 그대로 보관만 한다(해석 금지).
- `expiresAt`은 참고용. 서버가 쓸 때마다 연장하므로 클라이언트는 만료를 스스로 계산하지 않고 401만 처리한다.

## 3. 게임 데이터는 API가 아니다

`GET https://augmentlab.pages.dev/data/v1/manifest.json` — Cloudflare Pages 정적 파일. 형식·적용 규칙은 `data-release.md`.
