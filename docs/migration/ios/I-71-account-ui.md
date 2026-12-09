---
id: I-71
title: iOS 로그인·로그아웃·탈퇴 화면
wave: C1
status: done
depends: I-70
owns: native/ios/AugmentLab/UI/Account/
spec: auth.md §2·§3·§4·§6
app: A-71, W-71
---

# I-71 iOS 로그인·로그아웃·탈퇴 화면

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션의 선점·보드·자동 머지 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 SPM 의존성 금지.

## 목표
마이페이지의 계정 섹션과 로그인 시트(이메일 코드·Apple·Google), 로그아웃·계정 삭제.

## 체크리스트
- [x] `AccountSection` — 로그아웃 상태: "로그인하고 기기 간 빌드 동기화" 행 → 시트 / 로그인 상태: 로그인 이메일, 로그아웃, 계정 삭제(빨간 글자)
- [x] 로그인 시트 — Apple 버튼(`SignInWithAppleButton`, 테마 따라 흑/백) · Google 버튼(같은 크기, App Store 4.8) · 구분선 · 이메일 입력 → 코드 6자리 화면(`.oneTimeCode`, 60초 뒤 다시 보내기)
- [x] Apple: nonce 32바이트 → 요청엔 sha256 hex, 응답의 identityToken·authorizationCode·rawNonce를 `POST /v1/auth/apple`
- [x] Google: verifier 32바이트·challenge → `ASWebAuthenticationSession(url: <API>/v1/auth/google/start?platform=ios&challenge=…, callbackURLScheme: "augmentlab")` → 콜백의 `ticket`(또는 `error`) → `POST /v1/auth/ticket`
- [x] 오류 문구(ko·en): 코드 틀림, 너무 자주 요청(`Retry-After`), 오늘 메일 한도(→ Apple·Google 안내), 네트워크
- [x] 로그아웃: `AccountStore.signOut(local: false)` 전에 `SyncService.flush()`. 탈퇴 확인창 문구 `auth.md` §6
- [x] PKCE·nonce 생성은 순수 함수로 두고 단위 테스트(AugmentCore가 아니면 앱 쪽 테스트 대신 진행 기록에 수동 확인 방법)

## 사용자 확인
- [ ] 이메일 코드로 로그인 → 마이페이지에 이메일이 보인다
- [ ] Apple·Google 로그인(서버가 뜬 뒤)
- [ ] 로그아웃해도 빌드 목록이 그대로다

## 완료 기준
- [x] `make -C native/ios build && make -C native/ios test` 통과(시뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko:en:)`, 색·간격은 디자인 토큰만
- [x] `bash docs/migration/status.sh diff I-71` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help
- 한 일: `UI/Account/` — `AccountSection`(로그아웃: "로그인하고 기기 간 빌드 동기화" 행 → 시트 / 로그인: 로그인 이메일·로그아웃·계정 삭제(빨강, 확인창 문구 auth.md §6), 401 만료는 알림 한 번 → `dismissExpired`), `AccountLoginSheet`(`SignInWithAppleButton(.continue)` 다크=흰/라이트=검 · Google 버튼 같은 50pt·같은 모서리 · 또는 · 이메일 → 6자리 `.oneTimeCode`, 6자리 차면 바로 확인, 60초 다시 보내기·429면 Retry-After만큼), `AccountAuth`(verifier·nonce = 32바이트 base64url, challenge = base64url(sha256), nonce 해시 = sha256 hex, 구글 시작 주소 `platform=ios`, 콜백 `?ticket`/`?error` 읽기), `AccountStrings`(ko·en, 웹 strings.ts와 같은 말 + 애플 `invalid_token`·메일 한도는 "Apple이나 Google").
- 구글: SwiftUI `webAuthenticationSession.authenticate(using:callbackURLScheme: "augmentlab", preferredBrowserSession: .shared)` → `POST /v1/auth/ticket`. 창 닫기(취소)·Apple 취소는 조용히.
- 로그아웃: `SyncService.flush()` → `AccountStore.signOut()` → "로그아웃했어요. 이 기기의 빌드는 그대로예요."
- 순수 함수 확인(앱 타깃이라 swift test 밖): `swiftc native/ios/AugmentLab/UI/Account/AccountAuth.swift main.swift` — challenge가 서버 `challengeOf`(node crypto)와 같은 값, 토큰 43자 base64url, `nonceHash("abc")` = sha256 표준값, 시작 주소·콜백 3가지. 전부 통과.
- 주의점: 애플 로그인 권한(`com.apple.developer.applesignin`)은 이미 entitlements에 있다. 서버 `API_URL`(Info.plist)이 비어 있으면 모든 로그인이 "지금은 로그인할 수 없어요".
- 검증: `make build` 성공, `make test` 통과. 시뮬레이터는 띄우지 않음.

