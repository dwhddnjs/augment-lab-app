# 개인정보처리방침 개정 초안 (S-50)

> 지금 방침은 `gh-pages` 브랜치 `privacy/index.md`·`privacy/en/index.md`(GitHub Pages, push하면 바로 공개). 아래는 **바뀌는 절만** 쓴 초안이다. 사용자가 읽고 고친 뒤 `gh-pages`에 반영한다 — 서버를 배포하고 로그인을 켜는 출시 **7일 전**에(§12 "시행 7일 전부터 알림").
> **[확인]** 표시는 운영자가 정해야 하는 것.

바뀌는 것: §1(계정 생김) · §2(빌드가 서버로) · 새 §3a(계정 정보) · §4 표에 Oracle·Google(Gmail)·Apple/Google 로그인 · §5 보관 · §7 계정 삭제 · 시행일. 웹(augmentlab.pages.dev)도 같은 계정을 쓰므로 적용 범위에 넣는다.

---

## 한국어

시행일: **[확인] 2026-12-__** (공지일 + 7일)

jongwon lee(이하 "운영자")은 증강연구소 앱(iOS·Android)과 웹사이트(augmentlab.pages.dev, 이하 합쳐서 "서비스")를 운영하며 …(이하 같음)

### 1. 로그인은 선택입니다
로그인하지 않아도 서비스의 모든 기능을 쓸 수 있습니다. 로그인하면 여러 기기(웹·iPhone·Android)에서 저장한 빌드를 같이 볼 수 있습니다. 비밀번호는 받지 않으며 이메일 코드·Apple·Google 중 하나로 로그인합니다. 광고를 보여 주지 않고, 수집한 정보를 판매하거나 다른 앱·웹사이트에 걸친 추적에 쓰지 않습니다.

### 2. 기기 안에 저장되는 정보
- 저장한 빌드, 테마·언어 설정, 이미지 캐시는 기기(웹은 브라우저)에 저장됩니다.
- **로그인하지 않으면** 이 정보는 운영자에게 전송되지 않습니다. 로그인하면 저장한 빌드가 §3a처럼 서버에 보관됩니다.
- 로그인 상태를 유지하는 세션 정보는 기기의 안전한 저장소(iOS 키체인 등)에 둡니다.
- 백업 파일(.alab)은 …(이하 같음)

### 3a. 로그인하면 수집하는 정보 (새 절)

| 항목 | 목적 | 보유 기간 |
|---|---|---|
| 이메일 주소(Apple "이메일 가리기"를 고르면 Apple이 만든 중계 주소) | 로그인, 같은 사람의 여러 로그인 수단을 한 계정으로 잇기, 로그인 코드 메일 발송 | 계정 삭제 시까지 |
| 로그인 수단 식별자(Apple·Google 계정의 고유 번호) | 로그인 | 계정 삭제 시까지 |
| Apple 로그인 연결 토큰(암호화 보관) | 계정 삭제 때 Apple에 연결 해제를 요청하기 위해 | 계정 삭제 시까지 |
| 저장한 빌드(챔피언·증강·아이템 구성, 만든 날짜) | 기기 간 동기화 | 계정 삭제 시까지(빌드를 지우면 내용은 바로 지우고 "지웠다"는 표시만 남김) |
| 로그인 세션(기기별, 원문이 아닌 해시값으로 저장)·마지막 사용일 | 로그인 유지 | 마지막 사용 후 90일 또는 로그아웃 시 |
| 로그인 코드(해시값) | 이메일 로그인 확인 | 10분 |
| IP 주소 | 과도한 요청 차단(메모리에서만 잠깐 셈, 저장 안 함) | 저장 안 함 |

- 서버 오류 기록에는 이메일·코드·세션 값을 남기지 않습니다.

### 4. 처리 위탁과 국외 이전 (표에 추가)

| 수탁 업체 | 맡기는 일 | 이전 국가 | 전송 항목 | 보유 기간 |
|---|---|---|---|---|
| Oracle Corporation (Oracle Cloud) | 서버·데이터베이스·백업 보관 | 국내(**[확인]** 서울 또는 춘천 리전) | §3a 전부 | §3a·§5와 같음 |
| Google LLC (Gmail) | 로그인 코드 메일 발송 | 미국 | 이메일 주소, 로그인 코드 | Google 정책에 따름 **[확인]** |
| Cloudflare, Inc. | 웹사이트·게임 데이터 전송 | 미국 등(전 세계 CDN) | 접속 정보(IP 등) | Cloudflare 정책에 따름 |
| Apple Inc. / Google LLC | Apple·Google로 로그인할 때 본인 확인 | 미국 | 사용자가 그 업체에 직접 로그인 | 각 업체 정책에 따름 |

(PostHog·Sentry 줄은 그대로)

### 5. 보유 기간과 파기 (추가)
- 계정을 삭제하면 §3a의 정보를 **즉시** 지웁니다.
- 서버 데이터베이스 백업(암호화)은 매일 7일치·매주 4주치를 보관하므로, 삭제한 계정의 정보가 백업에서 사라지는 데 **최대 4주**가 걸립니다. 백업은 복구 용도로만 씁니다.
- **[확인]** 런북(`docs/server/deploy.md` §4)에 "한 달에 한 번 백업 하나를 운영자 컴퓨터로 내려받기"가 있다. 그대로 두면 이 사본은 최대 약 2달 남는다 → ① 내려받은 사본도 다음 달 사본을 받을 때 지운다고 쓰거나("최대 2개월") ② 이 절차를 빼고 "최대 4주"를 유지한다. 둘 중 하나로 정할 것.

### 7. 이용자의 권리 (바꿈)
- 로그인한 사용자는 앱·웹의 **마이페이지 → 계정 삭제**로 계정과 서버의 빌드를 언제든 지울 수 있습니다(기기에 저장된 빌드는 남습니다). 웹에서도 삭제할 수 있습니다: **[확인] https://augmentlab.pages.dev/mypage**
- 로그인 이메일은 마이페이지에서 볼 수 있습니다. 열람·정정·삭제 요청은 아래 이메일로도 받습니다.
- 로그인하지 않은 사용자의 이용 기록(§3)은 …(기존 문장 그대로)

---

## English

Effective date: **[confirm] 2026-12-__**

### 1. Signing in is optional
Every feature works without an account. Signing in lets you see the same saved builds on the web, iPhone and Android. There is no password: sign in with an email code, Apple or Google. …(rest unchanged)

### 2. Data stored on your device
- Saved builds, theme and language settings and image cache are stored on your device (or in your browser on the web).
- **If you don't sign in**, none of this is sent to us. If you sign in, your saved builds are kept on our server as described in 3a.
- Your sign-in session is kept in your device's secure storage (such as the iOS Keychain).

### 3a. Information collected when you sign in (new)

| What | Why | Kept for |
|---|---|---|
| Email address (an Apple relay address if you choose "Hide My Email") | Sign-in, linking your sign-in methods to one account, sending sign-in codes | Until you delete your account |
| Sign-in identifiers (your Apple/Google account ID) | Sign-in | Until you delete your account |
| Apple sign-in token (encrypted) | To revoke Apple sign-in when you delete your account | Until you delete your account |
| Saved builds (champion, augment and item selections, created date) | Syncing between devices | Until you delete your account (deleting a build removes its content right away and keeps only a "deleted" marker) |
| Sign-in sessions (per device, stored as a hash) and last-used date | Keeping you signed in | 90 days after last use, or until you sign out |
| Sign-in codes (hashed) | Verifying email sign-in | 10 minutes |
| IP address | Blocking excessive requests (counted briefly in memory, not stored) | Not stored |

- Server error logs never contain email addresses, codes or session tokens.

### 4. Processors and international transfer (added rows)

| Processor | Purpose | Country | Data | Kept for |
|---|---|---|---|---|
| Oracle Corporation (Oracle Cloud) | Server, database, backups | South Korea | Everything in 3a | As in 3a and 5 |
| Google LLC (Gmail) | Sending sign-in code emails | USA | Email address, sign-in code | Per Google's policy |
| Cloudflare, Inc. | Delivering the website and game data | USA and worldwide CDN | Connection data (such as IP) | Per Cloudflare's policy |
| Apple Inc. / Google LLC | Verifying your identity when you sign in with them | USA | You sign in with them directly | Per their policies |

### 5. Retention and deletion (added)
- When you delete your account, the data in 3a is deleted **immediately**.
- Encrypted database backups are kept for 7 days (daily) and 4 weeks (weekly), so deleted account data disappears from backups within **4 weeks** at most. Backups are used only for recovery.

### 7. Your rights (changed)
- Signed-in users can delete their account and its server-side builds at any time under **My Page → Delete account** in the app or on the web (builds saved on your device stay). Web: **[confirm] https://augmentlab.pages.dev/en/mypage**
- Your sign-in email is shown on My Page. You can also email us to access, correct or delete your data.

---

## 스토어 신고(같이 바꿀 것, `setup-accounts.md` §7)
- App Store Connect → 앱 개인정보: **연락처 정보 > 이메일 주소**, **식별자 > 사용자 ID**, **사용자 콘텐츠 > 기타(빌드)** — 목적 "앱 기능", 사용자와 연결됨, 추적 아님.
- Play Console → 데이터 보안: 같은 항목, 전송 중 암호화 예, 삭제 요청 가능 예, **계정 삭제 URL** = 위 웹 마이페이지 주소.
- iOS `PrivacyInfo.xcprivacy`에는 이메일 주소·사용자 ID가 이미 들어 있다. **[확인]** 빌드(사용자 콘텐츠 `NSPrivacyCollectedDataTypeOtherUserContent`)는 없다 — App Store Connect에 "사용자 콘텐츠"를 신고하면 이 파일에도 같은 항목을 넣는다.
