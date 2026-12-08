# 인증 명세 (로그인·세션·탈퇴)

엔드포인트 모양은 `api.md`. 여기는 순서·규칙·클라이언트가 할 일.

## 1. 세션 토큰

- 로그인에 성공하면 서버가 32바이트 난수 토큰을 만들어 `Session`으로 준다. DB에는 `sha256(토큰 + pepper)`만 저장한다(원문 없음).
- 유효 기간 90일. 인증된 요청이 올 때마다 `expires_at = now + 90일`, `last_used_at = now`(같은 날 여러 번이면 하루 한 번만 쓴다).
- 401 `unauthorized`를 받으면 클라이언트는 **로컬 로그아웃**한다: 토큰·`sync:state` 삭제, **빌드는 그대로**. 사용자에게 "다시 로그인해 주세요"를 한 번 보여 준다.
- 토큰 보관
  | 플랫폼 | 위치 | 키 |
  |---|---|---|
  | iOS | 키체인 `kSecClassGenericPassword`, `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly` | service `com.augmentlab.session` |
  | Android | 앱 전용 SharedPreferences(`allowBackup=false` 이미 설정) | `session` |
  | 웹 | `localStorage` | `session` |
  값은 `Session` JSON 그대로(`{token, expiresAt, user}`). 백업 `.alab` 대상이 아니다.

## 2. 이메일 코드

1. 사용자가 이메일 입력 → `POST /v1/auth/email/start`.
2. 서버: 이메일 정규화(앞뒤 공백 제거 + 소문자. 지메일 점·`+` 규칙은 건드리지 않는다) → 제한 확인 → 6자리 숫자 코드(암호학적 난수, 앞자리 0 허용) → `email_codes`에 `HMAC-SHA256(pepper, email + ":" + code)` 저장(10분) → 메일 발송.
   - 같은 이메일의 이전 미사용 코드는 지운다(마지막 코드만 유효).
   - 제한: 같은 이메일 60초 1회·시간당 5회, IP 시간당 20회, **전체 하루 400통**(넘으면 503 `daily_mail_limit`).
3. 메일: 제목 `증강연구소 로그인 코드 123456` / `Augment Lab sign-in code 123456`(locale). 본문에 코드·10분 유효·"요청하지 않았다면 무시". 제목에 코드가 있어 iOS 키보드 자동 채우기가 된다.
4. 사용자가 코드 입력 → `POST /v1/auth/email/verify`. 서버: 최신 코드 행과 HMAC 비교(상수 시간). 틀리면 `attempts+1`, **5번 틀리면 그 코드 삭제**. 맞으면 코드 삭제 → §5 계정 찾기/만들기 → 세션 발급.
5. 화면: 코드 입력칸 6자리(`one-time-code` 자동 채우기), "다시 보내기"는 60초 뒤 활성.

## 3. 구글 (서버 경유 PKCE — 세 플랫폼 같은 길)

```
앱/웹                          서버                               구글
 │ verifier(32바이트 난수) 생성
 │ challenge = base64url(sha256(verifier))
 │── GET /google/start?platform&challenge&return ──▶│
 │                               │ auth_flows 저장(state, 서버용 PKCE, challenge, platform, return)
 │◀──────────── 302 구글 로그인 ─────────────────────│
 │──────────────── 사용자 로그인 ──────────────────────────────────────▶│
 │                               │◀── 302 /google/callback?code&state ──│
 │                               │ state로 auth_flows 찾기 → code 교환(서버 PKCE) → id_token 검증
 │                               │ → §5 계정 찾기/만들기 → ticket 발급(60초, 1회)
 │◀── 302 augmentlab://auth?ticket= / 웹 <return>#ticket= ──│
 │── POST /v1/auth/ticket {ticket, verifier} ─────▶│ sha256(verifier) == challenge 확인 → 세션
```
- 열기: iOS `ASWebAuthenticationSession`(callbackURLScheme `augmentlab`, `prefersEphemeralWebBrowserSession = false`), Android 기본 브라우저 Intent → `augmentlab://auth` 딥링크(이미 등록된 스킴), 웹은 페이지 이동.
- 웹은 `verifier`를 `sessionStorage`에 두고 돌아오면 `#ticket`을 읽은 즉시 `history.replaceState`로 주소에서 지운다.
- `return`(웹): `/`로 시작하는 경로만. 개발 환경(`NODE_ENV !== production`)에서는 `http://localhost:<포트>/…` 절대 주소도 허용한다(워크트리별 dev 포트).
- id_token 검증: 서명(구글 JWKS) · `iss` · `aud = 구글 웹 클라이언트 ID` · `exp`. **`email_verified === true`일 때만** 이메일로 계정을 잇는다(아니면 409 `email_unverified`).
- `auth_flows` 행은 10분 뒤 무효, ticket 교환에 성공하면 삭제.
- 구글 콘솔에는 **서버 콜백 주소 하나만** 등록한다(앱·웹·포트별 등록 없음). 범위는 `openid email`만.

## 4. 애플 (iOS)

1. 앱: nonce 원문(32바이트 난수) 생성 → `ASAuthorizationAppleIDRequest`에 `sha256(nonce)` hex, 범위 `.email`.
2. 성공하면 `identityToken`·`authorizationCode`·`rawNonce`를 `POST /v1/auth/apple`로.
3. 서버: 애플 JWKS로 서명 검증 · `iss = https://appleid.apple.com` · `aud = com.augmentlab` · `exp` · `nonce == sha256(rawNonce)`. `email_verified`는 불리언 `true` 또는 **문자열 `"true"`** 둘 다 참으로 본다.
4. 이메일은 첫 로그인 토큰에만 확실히 들어 있다. 이메일이 없는데 `subject`로 찾은 identity도 없으면 `invalid_token`(사용자가 설정 > Apple ID에서 앱 연결을 끊고 다시 시도).
5. 처음 연결이면 `authorizationCode`를 애플 `/auth/token`에서 교환해 **refresh token을 암호화(AES-256-GCM, 키는 서버 .env)해 `identities.apple_refresh_token`에 저장**. 탈퇴 때 `/auth/revoke`로 취소한다(App Store 필수). client_secret은 .p8 키로 ES256 서명한 JWT(서버가 만든다).
6. 화면: 애플 버튼은 시스템 `SignInWithAppleButton`, 구글 버튼과 같은 크기(App Store 4.8).
7. "이메일 가리기"를 고른 사용자는 `@privaterelay.appleid.com` 주소가 계정 이메일이 된다. 그 주소로 코드 메일을 보내려면 **애플 개발자 콘솔에 발신 Gmail 등록**이 필요하다(`docs/server/setup-accounts.md`).

## 5. 계정 찾기/만들기 (세 방식 공통, 한 트랜잭션)

1. `(provider, subject)`로 identity를 찾으면 → 그 사용자. (이메일 코드는 subject = 정규화 이메일)
2. 없으면 검증된 이메일로 `users`를 찾는다 → 있으면 그 사용자에 identity를 **추가**(계정 연결).
3. 그래도 없으면 `users` + identity를 새로 만든다.
- 같은 검증된 이메일 = 같은 계정. 그래서 웹에서 구글로, 폰에서 이메일 코드로 들어와도 같은 빌드를 본다.
- 애플 가리기 주소로 가입한 사람이 구글 실주소로 들어오면 **다른 계정**이 된다. 마이페이지에 "로그인 이메일"을 보여 준다. 계정 합치기는 요청이 오면 그때 만든다.

## 6. 로그아웃·탈퇴 때 클라이언트가 할 일

| 상황 | 순서 | 로컬 빌드 |
|---|---|---|
| 로그아웃 | 마지막 동기화 1번 시도(실패해도 진행) → `POST /logout`(실패해도 진행) → 토큰·`sync:state` 삭제 | **남긴다** |
| 401 | 토큰·`sync:state` 삭제 → "다시 로그인" 안내 | **남긴다** |
| 탈퇴 | 확인창("계정과 서버의 빌드가 모두 삭제됩니다. 이 기기의 빌드는 남습니다") → `DELETE /v1/me` → 성공하면 토큰·`sync:state` 삭제 | **남긴다** |
| 다른 계정으로 로그인 | `sync:state.userId`가 다르면 `sync:state`를 비우고 시작(= 합집합 동기화) | 남긴다(새 계정에 올라간다) |

- 탈퇴 경로는 세 플랫폼 마이페이지 모두에 있다. 웹에도 있어야 한다(Google Play는 앱 밖 삭제 경로를 요구한다).
- 로그인 화면은 공용 UI(iOS `UI/Account`, Android `ui/account`)이고 마이페이지에서 연다. 피처끼리 참조하지 않는다.
