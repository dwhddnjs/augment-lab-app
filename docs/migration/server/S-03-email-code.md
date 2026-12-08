---
id: S-03
title: 이메일 코드 로그인 — 발송·검증·속도 제한·테스트 메일함
wave: S1
status: todo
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
- [ ] 코드 생성(암호학적 난수 6자리)·HMAC(`CODE_PEPPER`)·상수 시간 비교 — 순수 함수 + 단위 테스트
- [ ] `POST /v1/auth/email/start` — 이전 코드 삭제 → 저장(10분) → 발송. 이메일 존재 여부가 응답에 드러나지 않게(항상 204)
- [ ] 제한: 이메일 60초 1회·시간당 5회, IP 시간당 20회, 전체 하루 400통(KST 자정 초기화) → 429 `rate_limited`(+`Retry-After`) / 503 `daily_mail_limit`
  - `ponytail:` 카운터는 프로세스 메모리(서버 1대). 재시작하면 초기화된다 — 여러 대가 되면 DB로
- [ ] `POST /v1/auth/email/verify` — 5번 틀리면 코드 삭제, 맞으면 삭제 → `findOrCreateUser(EMAIL, email, email, true)` → `issueSession`
- [ ] 메일 본문 ko·en(제목에 코드), 발송은 `Mailer` 인터페이스: 운영 = nodemailer SMTP(587 STARTTLS), 테스트 = 메모리 메일함
- [ ] `src/testing/` — `GET /test/mailbox?email=` → 마지막 코드(테스트·e2e 환경에서만 모듈 등록, 운영 빌드엔 라우트 없음). 통합 테스트로 운영 설정에서 404 확인
- [ ] 로그에 이메일·코드를 찍지 않는다(이메일은 sha256 앞 8자로)
- [ ] 통합: 정상 왕복, 만료, 5회 실패, 재발송 60초, 시간당 5회, 하루 한도 503

## 완료 기준
- [ ] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [ ] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [ ] `bash docs/migration/status.sh diff S-03` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 사용자 확인
- [ ] 실제 Gmail로 받은 코드 메일의 제목·본문(ko·en)이 자연스럽다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
