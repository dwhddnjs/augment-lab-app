# Android 출시 절차 (서명 AAB → Play 내부 테스트 → 프로덕션)

Play의 기존 앱 porcana(`com.porcana`)에 **업데이트로** 올린다. 왜·무엇을 바꾸는지는 `docs/migration/porcana-to-augmentlab.md`.

## 0. 한 번만

- **업로드 키**: `native/android/keystore.properties`(gitignore, 권한 600). 형식은 `keystore.properties.example`.
  - 키: `~/Desktop/google keys/porcana/@dwhddnjs__porcana-app.jks` — EAS production 키와 같다(SHA1 `E8:BF:B1:81:D2:AF:9D:BD:2F:1C:9E:D3:FB:10:4D:45:68:02:73:94`).
  - 원본 사본: `~/Desktop/google keys/porcana/keystore.properties`. 새 워크트리에는 파일이 없으니 `native/android/`로 복사한다.
  - 비밀번호를 다시 봐야 하면: porcana 폴더에서 `eas credentials -p android` → production → Keystore → Download existing keystore.
  - 파일이 없으면 release는 **서명 없이** 빌드된다(Play가 거부한다).
- **Sentry 토큰**: R8 매핑 업로드는 `SENTRY_AUTH_TOKEN`을 읽는다(iOS dSYM과 같은 토큰·프로젝트 `aram-augment-lab/augment-lab-app`). 없으면 경고만 나고 빌드는 통과한다 → 6번으로 나중에.

## 1. versionCode

- `app/build.gradle.kts`의 `versionCode`는 **Play에 올라간 최댓값보다 커야 한다**. 2026-12-03 기준 porcana 프로덕션 최신 16(1.3.0) → 증강연구소 첫 빌드 **17**.
- 업로드마다 1씩 올린다. 확인: Play Console → 앱 번들 탐색기.
- porcana는 이제 EAS로 빌드하지 않는다(올리면 증강연구소를 porcana로 덮는다).

## 2. 빌드

```sh
SENTRY_AUTH_TOKEN=<토큰> make -C native/android release     # → app/build/outputs/bundle/release/app-release.aab
jarsigner -verify native/android/app/build/outputs/bundle/release/app-release.aab   # "jar verified."
```

- R8(`isMinifyEnabled`·`isShrinkResources`)이 켜져 있다. 직렬화(`@Serializable`)는 kotlinx 플러그인 규칙이 지킨다 — 앱 고유 규칙은 `app/proguard-rules.pro`(지금 없음).

## 3. 업로드

Play Console → porcana → 테스트 및 출시 → **내부 테스트** → 새 버전 만들기 → AAB 업로드 → 출시 노트(아래) → 검토 후 출시.
같은 버전을 **프로덕션**으로 승격하기 전에 `porcana-to-augmentlab.md` §4-1(앱 콘텐츠)·§4-2(스토어 등록정보)를 먼저 바꾼다.

## 4. 확인 (A-43 사용자 확인 2줄)

- [ ] 내부 테스트 빌드가 기기에서 실행된다 — release(R8)로 홈·칼바람·커스텀·아이템 선택·내 빌드·빌드 상세·티어리스트·마이페이지·데이터 관리(내보내기/가져오기)를 한 번씩.
- [ ] Sentry에 테스트 오류가 난독화 풀린 스택으로 찍힌다.
  - 매핑이 올라갔는지: Sentry → Project Settings → **ProGuard**에 이 빌드의 UUID가 있다(6번 명령의 UUID와 대조).
  - 실제 오류: 테스트 크래시 버튼은 없다. 확인용 빌드에서만 임시로 `Sentry.captureMessage("A-43 test")`를 한 번 부르고, 스택에 원래 클래스·함수 이름이 보이면 통과. 확인 뒤 되돌린다.

## 5. 기기에 남은 porcana 데이터

첫 실행에 `PorcanaCleanup`(A-45)이 지운다. 따로 할 일 없음.

## 6. 매핑을 나중에 올리기

```sh
AAB=native/android/app/build/outputs/bundle/release/app-release.aab
UUID=$(unzip -p $AAB base/assets/sentry-debug-meta.properties | sed -n 's/^io.sentry.ProguardUuids=//p')
SENTRY_AUTH_TOKEN=<토큰> npx -y @sentry/cli upload-proguard --org aram-augment-lab --project augment-lab-app \
  --uuid $UUID native/android/app/build/outputs/mapping/release/mapping.txt
```

매핑은 빌드마다 다르다 — **올린 AAB를 만든 그 빌드**의 `mapping.txt`여야 한다.

## 7. 데이터 보안 (Play Console → 정책 → 앱 콘텐츠 → 데이터 보안)

근거: `infra/analytics/Analytics.kt`(release에서만 켜짐), 권한은 INTERNET뿐, `allowBackup=false`. 로그인은 선택(A-71) — 로그인한 사람만 이메일·로그인 수단 ID·빌드가 서버에 간다.

| 항목 | 수집 | 공유 | 목적 | 선택 여부 |
|---|---|---|---|---|
| 개인 정보 > 이메일 주소 (로그인) | O | X | 계정 관리, 앱 기능 | 선택 |
| 개인 정보 > 사용자 ID (서버 계정 ID, 구글·애플 로그인 식별자) | O | X | 계정 관리, 앱 기능 | 선택 |
| 앱 활동 > 기타 사용자 생성 콘텐츠 (동기화되는 빌드) | O | X | 앱 기능 | 선택 |
| 앱 활동 > 앱 상호작용 (화면 이동·체류, 세션 리플레이) | O | X | 분석 | 필수 |
| 앱 정보 및 성능 > 비정상 종료 로그 | O | X | 앱 기능 | 필수 |
| 앱 정보 및 성능 > 진단 (에러 순간 스크린샷 포함) | O | X | 앱 기능 | 필수 |
| 기기 또는 기타 ID (PostHog 익명 ID — 앱이 만든 값) | O | X | 분석 | 필수 |
| 이름·위치·연락처·사진·파일·메시지·금융 | X | – | – | – |

- 데이터 공유 없음(Oracle·Gmail·PostHog·Sentry는 대신 처리하는 서비스 제공자). 데이터 판매 없음. 전송 중 암호화: 예.
- **계정 만들기: 예**(이메일 코드·구글 로그인). **계정 삭제**: 앱 안(마이페이지 → 계정 삭제) + 웹 URL `https://augmentlab.pages.dev/mypage`. 계정 없이 데이터만 지우는 요청: 해당 없음(로그인 안 하면 서버에 개인 데이터가 없다).
- 세션 리플레이는 텍스트·이미지 마스킹이 꺼져 있고, 계정 화면(이메일·코드)만 `analyticsPrivate()`로 가린다 — 개인정보처리방침에 적혀 있다(gh-pages `privacy/`).
- iOS 앱 개인정보 라벨(`native/ios/RELEASE.md` §7)과 항목을 맞춘다. 이 표가 바뀌면 그쪽도 고친다.

## Play '새로운 기능' 초안 (500자 이내)

> porcana 사용자에게는 전혀 다른 앱으로 바뀌는 업데이트다 — 첫 줄에 서비스 전환을 알린다(기만 정책 대비, `porcana-to-augmentlab.md` §5).
> iOS 문구의 "빌드·설정이 그대로 이어집니다"는 쓰지 않는다: Android는 증강연구소 기존 사용자가 없고, porcana 데이터는 지운다.

**ko-KR**
```
포르카나 서비스가 종료되고 '증강연구소'로 새로 태어났습니다.
· 칼바람 나락 증강 드래프트 연습
· 커스텀 빌드 만들기·저장·백업
· 챔피언 티어리스트
포르카나 계정과 앱 데이터는 더 이상 쓰이지 않으며 이 기기에서 삭제됩니다.
```

**en-US**
```
Porcana has been discontinued and is reborn as Augment Lab.
· Practice ARAM augment drafts
· Create, save and back up custom builds
· Champion tier list
Your Porcana account and app data are no longer used and are removed from this device.
```
