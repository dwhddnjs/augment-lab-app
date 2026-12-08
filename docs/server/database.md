# 데이터베이스 — 테이블과 관계(ERD)

PostgreSQL 17, 테이블 6개. 정답은 `server/prisma/schema.prisma`(S-01이 이 문서대로 만든다).

## 1. ERD

```mermaid
erDiagram
  users ||--o{ identities : "로그인 수단"
  users ||--o{ sessions   : "로그인한 기기"
  users ||--o{ builds     : "칼바람 빌드"
  users |o--o{ auth_flows : "구글 로그인 진행 중"

  users {
    uuid id PK
    citext email UK "검증된 대표 이메일"
    bigint build_rev "빌드 변경 번호(동기화 cursor)"
    timestamptz created_at
  }
  identities {
    uuid id PK
    uuid user_id FK
    enum provider "EMAIL | GOOGLE | APPLE"
    text subject "그 회사가 준 사용자 번호"
    citext email
    text apple_refresh_token "암호화, 탈퇴 때 애플 취소용"
    timestamptz created_at
  }
  sessions {
    uuid id PK
    uuid user_id FK
    text token_hash UK "토큰의 해시(원문 없음)"
    enum platform "IOS | ANDROID | WEB"
    timestamptz last_used_at
    timestamptz expires_at
  }
  builds {
    uuid user_id PK, FK
    text id PK "앱이 만든 빌드 id 그대로"
    jsonb payload "빌드 JSON 통째, 지우면 null"
    bigint rev "바뀐 순번"
    timestamptz deleted_at "지운 표시"
  }
  email_codes {
    uuid id PK
    citext email
    text code_hmac "코드의 HMAC"
    int attempts "틀린 횟수"
    timestamptz expires_at
    timestamptz created_at
  }
  auth_flows {
    text state PK
    text google_verifier "서버-구글 PKCE"
    text client_challenge "앱-서버 PKCE"
    enum platform
    text return_to "웹이 돌아갈 경로"
    uuid user_id FK "콜백 뒤 채움"
    text ticket_hash UK "1회용 교환권 해시"
    timestamptz expires_at
  }
```

선 읽는 법: `||--o{` = "하나 ─ 여러 개(0개 이상)". `|o--o{` = "없을 수도 있는 하나 ─ 여러 개".

## 2. 관계를 말로 풀면

### `users` ─ `identities` (1 : N) — "한 사람, 로그인 버튼 여러 개"
- 구글로 가입한 사람이 나중에 같은 이메일로 코드 로그인을 하면 `identities`에 줄이 하나 **더 붙는다**. `users`는 그대로.
- 그래서 어느 버튼으로 들어와도 같은 빌드를 본다.
- `(provider, subject)`는 겹치면 안 된다(unique). 구글의 `sub`, 애플의 `sub`, 이메일 코드는 이메일 자체가 subject.

### `users` ─ `sessions` (1 : N) — "로그인돼 있는 기기 목록"
- 폰 로그인 1줄, 웹 로그인 1줄… 로그아웃 = 그 줄 삭제.
- 토큰 원문은 저장하지 않는다. DB가 털려도 해시로는 로그인할 수 없다(비밀번호 저장과 같은 원리).

### `users` ─ `builds` (1 : N) — "칼바람 빌드"
- 빌드 하나 = 한 줄. 내용은 `payload`에 **JSON 그대로**. 빌드는 통째로 읽고 쓰는 "문서"이고 수정이 없어서 챔피언·증강·아이템을 칸마다 쪼갤 이유가 없다. 앱이 나중에 필드를 더해도 서버는 손댈 필요가 없다.
- 기본 키가 `(user_id, id)` 두 칸이다. 빌드 id는 기기에서 만든 것이라 사용자끼리 겹칠 수 있어서.
- 지우면 줄을 없애지 않고 `deleted_at`만 채운다(**지운 표시**). 그래야 꺼져 있던 다른 기기가 나중에 "지워졌다"를 받을 수 있다.
- `rev`: 이 빌드가 마지막으로 바뀐 순번. 기기는 "어디까지 받았나(cursor)"보다 큰 `rev`만 받아 간다.

### `users.build_rev` — 사용자별 번호표
- 그 사람의 빌드가 바뀔 때마다 +1, 바뀐 빌드의 `rev`에 그 번호를 적는다.
- 전체 공용 번호(시퀀스)를 쓰지 않는 이유: 같은 사람이 폰과 웹에서 **동시에** 동기화하면, 먼저 번호를 받고 늦게 저장된 변경을 다른 쪽이 건너뛸 수 있다. 사용자 줄을 잠그고(`SELECT … FOR UPDATE`) 그 사람 번호표를 쓰면 줄을 서게 되어 놓치지 않는다.

### `email_codes` — 혼자 사는 표
- 가입 전에도 코드를 보내야 하니 `users`와 연결하지 않는다.
- 코드 원문이 아니라 서버 비밀키로 만든 HMAC만 저장. 6자리는 그냥 해시면 100만 번만 돌려 보면 풀린다.

### `auth_flows` — 구글 로그인 왕복 동안만 사는 임시 표
- 구글로 갔다 돌아오는 10분 동안의 메모. 끝나면 지운다.

## 3. 지울 때 — `ON DELETE CASCADE`
탈퇴 = `users` 한 줄 삭제 → 그 사람의 `identities`·`sessions`·`builds`·`auth_flows`가 **DB가 알아서** 같이 지워진다. 코드에서 하나씩 지우다 빠뜨릴 일이 없다.

## 4. 크기 어림
- 빌드 하나 JSON ≈ 300바이트. 사용자 1만 명 × 빌드 50개 = 50만 줄 ≈ 150MB. 무료 VM 디스크(100GB)에 여유가 크다.
- 지운 표시는 지우지 않는다(줄이 작다). 많아지면 그때 오래된 것을 정리한다(`spec/sync.md` §2).

## 5. 인덱스
| 표 | 인덱스 | 쓰는 곳 |
|---|---|---|
| `builds` | `(user_id, rev)` | 동기화: "이 사람의 cursor 이후 변경" |
| `identities` | unique `(provider, subject)` | 로그인 때 찾기 |
| `sessions` | unique `token_hash` | 모든 인증 요청 |
| `email_codes` | `email` | 코드 확인 |
| `users` | unique `email` | 계정 연결 |

`citext` = 대소문자를 무시하는 문자열 타입. `A@B.com`과 `a@b.com`을 같은 이메일로 본다.
