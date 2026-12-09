---
id: S-03
title: 이메일 코드 로그인 — 발송·검증·속도 제한·테스트 메일함
wave: S1
status: done
depends: S-02
owns: server/src/email/, server/src/testing/, server/test/email/
spec: auth.md §2, api.md §1 이메일 코드
---

# S-03 이메일 코드 로그인 — 발송·검증·속도 제한·테스트 메일함

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
비밀번호 없는 6자리 코드 로그인. 남의 메일함에 폭탄을 보내는 남용을 막는 제한이 핵심이다.

## 체크리스트
- [ ] **가장 먼저**: 사용자의 전용 Gmail 앱 비밀번호로 실제 발송 1통 확인(`docs/server/setup-accounts.md` §3). 안 되면 진행 기록에 적고 테스트 메일함으로 계속
- [x] 코드 생성(암호학적 난수 6자리)·HMAC(`CODE_PEPPER`)·상수 시간 비교 — 순수 함수 + 단위 테스트
- [x] `POST /v1/auth/email/start` — 이전 코드 삭제 → 저장(10분) → 발송. 이메일 존재 여부가 응답에 드러나지 않게(항상 204)
- [x] 제한: 이메일 60초 1회·시간당 5회, IP 시간당 20회, 전체 하루 400통(KST 자정 초기화) → 429 `rate_limited`(+`Retry-After`) / 503 `daily_mail_limit`
  - `ponytail:` 카운터는 프로세스 메모리(서버 1대). 재시작하면 초기화된다 — 여러 대가 되면 DB로
- [x] `POST /v1/auth/email/verify` — 5번 틀리면 코드 삭제, 맞으면 삭제 → `findOrCreateUser(EMAIL, email, email, true)` → `issueSession`
- [x] 메일 본문 ko·en(제목에 코드), 발송은 `Mailer` 인터페이스: 운영 = nodemailer SMTP(587 STARTTLS), 테스트 = 메모리 메일함
- [x] `src/testing/` — `GET /test/mailbox?email=` → 마지막 코드(테스트·e2e 환경에서만 모듈 등록, 운영 빌드엔 라우트 없음). 통합 테스트로 운영 설정에서 404 확인
- [x] 로그에 이메일·코드를 찍지 않는다(이메일은 sha256 앞 8자로)
- [x] 통합: 정상 왕복, 만료, 5회 실패, 재발송 60초, 시간당 5회, 하루 한도 503

## 완료 기준
- [x] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [x] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [x] `bash docs/migration/status.sh diff S-03` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 사용자 확인
- [ ] 실제 Gmail로 받은 코드 메일의 제목·본문(ko·en)이 자연스럽다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 이메일 코드 로그인 — 실제 Gmail 발송은 못 함(앱 비밀번호 없음)

**한 일**
- `src/email/code.ts`(순수): `newCode`(`randomInt`, 앞자리 0)·`codeHmac`(HMAC-SHA256 `CODE_PEPPER`, `email:code`)·`sameHmac`(`timingSafeEqual`)·`emailTag`(sha256 앞 8자, 로그용)·`kstDay`·`mailText(ko|en)`·`Limiter`(키별 슬라이딩 윈도, 막힌 시도는 기록 안 함). 단위 8개
- `src/email/mailer.ts`: `Mailer` 추상 클래스 → `SmtpMailer`(nodemailer, 587 STARTTLS·465면 TLS, 보낸이 `"증강연구소 Augment Lab" <MAIL_FROM>`) / `MemoryMailer`(테스트). 공급자는 `NODE_ENV=test` → 메모리, SMTP 값 있음 → SMTP, 없음 → null(`start`가 503 `not_configured`)
- `src/email/email.service.ts`: `start` = 하루 400통(KST 자정) → IP 시간당 20(`RATE_LIMIT=on`일 때만, 전역 제한과 같은 스위치) → 이메일 60초 1·시간당 5 → 이전 코드 삭제 + 새 코드(트랜잭션) → 발송. 발송 실패는 주소 없이 `emailTag`와 오류 코드만 로그, 500. `verify` = 최신 코드 → 만료면 지우고 400 → 틀리면 attempts+1, 5번이면 삭제 → 맞으면 `deleteMany`로 지운 쪽만 통과(동시 두 번 방지) → `findOrCreateUser(EMAIL)` → `issueSession`
- 429에 `Retry-After`(초)를 컨트롤러가 단다. 입력은 zod: 이메일 254자·형식, 모르는 locale은 en, code 6자리 숫자, platform ios|android|web
- `src/testing/`: `GET /test/mailbox?email=` → `{subject, text, code}`(없으면 404). `EmailModule`을 import해 같은 `MemoryMailer`를 본다
- 통합 11개: 정상 왕복(정규화·한 번만·providers email)·en/모르는 locale·기존 사용자 연결·10분 만료·4번 틀려도 통과/5번이면 삭제·재발송 60초(Retry-After 60, 새 코드만)·시간당 5통(Retry-After 3300)·하루 400통 503 → KST 자정 해제·IP 20통·입력 거부 7종·운영 설정 503 `not_configured` + 메일함 404

**공개 API**
- `EmailModule`이 `Mailer`를 export(S-11 e2e도 `/test/mailbox`로 코드를 읽는다)
- 오류 코드: `invalid_code`·`rate_limited`·`daily_mail_limit`·`not_configured`(spec 목록에 없는 마지막 것은 SMTP 미설정 운영 서버에서만)

**주의점**
- 제한 카운터(이메일·IP·하루)는 프로세스 메모리 — 재시작하면 초기화(`ponytail:` 주석). 서버가 여러 대가 되면 DB로
- IP 시간당 20은 HTTP로 시험할 수 없다(전역 `/v1/auth/*` 20/분 throttler가 먼저 막는다) → 서비스를 직접 불러 시험
- 못 함: 체크리스트 첫 줄(실제 Gmail 발송) — 사용자의 전용 Gmail 앱 비밀번호가 아직 없다. 받으면 `server/.env`에 `SMTP_HOST=smtp.gmail.com`·`SMTP_USER`·`SMTP_PASS`를 넣고 `npm --prefix server run start:dev` 뒤 `curl -X POST localhost:<포트>/v1/auth/email/start -H 'content-type: application/json' -d '{"email":"<내 주소>","locale":"ko"}'`. 데이터센터 IP(Oracle)에서 첫 발송 때 구글 보안 경고가 올 수 있다 → S-50에서 VM으로 한 번 더

**사용자가 볼 것**
- 실제 메일 제목·본문(ko·en) — 위 명령으로 한 통씩

