---
id: A-71
title: Android 로그인·로그아웃·탈퇴 화면
wave: C1
status: done
depends: A-70
owns: native/android/app/src/main/java/com/augmentlab/ui/account/, native/android/app/src/test/java/com/augmentlab/ui/account/
spec: auth.md §2·§3·§6
app: I-71, W-71
---

# A-71 Android 로그인·로그아웃·탈퇴 화면

> 시작 전에 `docs/migration/README.md` §세션 규칙, `spec/android-mapping.md`, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 Gradle 의존성 금지(HTTP는 `HttpURLConnection`, 브라우저는 `ACTION_VIEW` Intent).

## 목표
I-71과 같은 화면. Android는 Apple 로그인이 없다(애플로 가입한 사람은 같은 이메일 코드로 들어온다).

## 체크리스트
- [x] `AccountSection` — I-71과 같은 행 구성
- [x] 로그인 시트 — Google 버튼 · 구분선 · 이메일 → 코드 6자리(자동 채우기 `KeyboardType.NumberPassword` + `autofill` 힌트), 60초 다시 보내기
- [x] Google: verifier·challenge(순수 함수 + JVM 테스트) → `ACTION_VIEW`로 `<API>/v1/auth/google/start?platform=android&challenge=…` → `augmentlab://auth?ticket=` 딥링크(A-70 연결 지점) → `POST /v1/auth/ticket`. verifier는 프로세스가 죽어도 남게 SharedPreferences에 잠깐 보관(10분)
- [x] 오류 문구(ko·en)·~~로그아웃 전 `flush()`~~(승격 후보)·탈퇴 확인창 — I-71과 같은 문구

## 사용자 확인
- [ ] 이메일 코드·Google 로그인, 로그아웃해도 빌드 유지

## 완료 기준
- [x] `make -C native/android build && make -C native/android test` 통과(에뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko = …, en = …)`, 색·간격은 `ui/design` 토큰만
- [x] `bash docs/migration/status.sh diff A-71` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — 로그아웃 전 `SyncService.flush()`: SyncService가 MainActivity 안에만 있어 화면에서 못 잡는다 → `LocalSyncService`(MainActivity `CompositionLocalProvider`)를 두면 `AccountSection`의 로그아웃 행에서 `flush()` 한 줄. 지금은 생략 — 빌드는 기기에 남고 다음 로그인의 합집합이 올린다. 놓치는 건 "로그아웃 2초 안에 지운 빌드"의 삭제 전파뿐

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 계정 섹션·로그인 시트·구글 왕복·탈퇴

**한 일**
- `AccountSection.kt`(마이페이지 맨 위, A-70 자리)
  - 로그아웃 상태: "로그인" 행(`account-circle`, "웹과 앱에서 같은 빌드를 봅니다") → 시트
  - 로그인 상태: 이메일(`envelope`) · 로그아웃(`logout`) · 계정 삭제(`trash`, `status.danger`) → `IosAlert` 확인창(auth.md §6 문구, destructive) → `deleteAccount()`
  - 성공 알림은 `Toast`, 오류는 `IosAlert`. 401로 풀렸으면 "다시 로그인" 알림 한 번(`dismissExpired`)
- `LoginSheet.kt`: `ModalBottomSheet`(내용 높이, 위 모서리 38, 시트 딤)
  - Google 버튼 · 또는 · 이메일(`KeyboardType.Email`, 자동 채우기 `ContentType.EmailAddress`) → 코드 6자리
  - 코드 칸: `KeyboardType.NumberPassword`, `ContentType.SmsOtpCode`, 숫자만, 6자리가 차면 바로 확인
  - 60초 다시 보내기(429면 Retry-After초), 이메일 바꾸기, 오류는 liveRegion
- 구글(`GoogleAuth.kt`)
  - `newVerifier`(32바이트)·`challengeOf`(S256)·`googleStartUrl`(`platform=android`) → `ACTION_VIEW`
  - verifier는 `PendingVerifier`(SharedPreferences `auth:verifier`, 10분, 한 번 꺼내면 지움)와 `AccountStore.pendingVerifier`에 둔다
  - 딥링크 `augmentlab://auth?ticket|error` → `authCallback` → `POST /v1/auth/ticket` → `signIn`
- 문구 ko·en은 웹 W-71과 같다. `errorText`: cancelled는 조용히, invalid_ticket·expired는 시간 초과 문구

**테스트**: `GoogleAuthTest` 5개 — RFC 7636 부록 B challenge, verifier 모양(서버 정규식), 시작 주소, PendingVerifier 한 번·10분·깨진 값, 오류 → 문구(ko·en). `make -C native/android build`·`test` 통과. 에뮬레이터는 안 띄웠다

**사용자가 볼 것**
- 디버그 빌드 `-PapiUrl=http://10.0.2.2:<서버 포트>` + 서버 `NODE_ENV=test`(테스트 메일함): 이메일 코드 로그인 → 로그아웃해도 빌드 유지 → 계정 삭제
- 구글은 OAuth 클라이언트가 생긴 뒤(S-50)

