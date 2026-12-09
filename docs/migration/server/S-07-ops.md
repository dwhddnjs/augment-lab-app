---
id: S-07
title: 운영 — Docker 이미지·compose·Caddy·백업·런북
wave: S2
status: done
depends: S-01
owns: server/Dockerfile, server/.dockerignore, deploy/
spec: docs/server/deploy.md
---

# S-07 운영 — Docker 이미지·compose·Caddy·백업·런북

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
같은 상자(Docker)를 맥·Oracle·집 PC 어디서든 띄울 수 있게 한다. 서버 하나가 죽어도 데이터는 백업에서 살린다.

## 체크리스트
- [x] `server/Dockerfile` — 멀티 스테이지(의존성 → 빌드 → `node:22-slim` 실행), `linux/arm64`·`amd64` 둘 다 빌드됨, root 아닌 사용자, `prisma migrate deploy`를 실행할 수 있는 별도 명령
- [x] `deploy/compose.prod.yml` — `caddy`(80·443, 볼륨에 인증서) + `api`(GHCR 이미지 태그는 `.env`의 `API_TAG`) + `postgres:17`(바깥 포트 없음, 볼륨). 재시작 정책 `unless-stopped`, 로그 크기 제한
- [x] `deploy/Caddyfile` — `{$API_HOST}` → `api:3000`, 보안 헤더, 접근 로그에 Authorization 안 남김, `/google*.html`(Search Console 소유 확인 파일)은 VM 폴더에서 정적으로
- [x] `deploy/.env.example` — 필요한 값 목록(실제 값은 VM에만). 비밀값 설명
- [x] `deploy/deploy.sh <태그>` — 이전 태그 기록 → pull → migrate → `up -d api` → `/healthz` 30초 대기 → 실패면 이전 태그로 되돌림. SSH 강제 명령(`authorized_keys`의 `command=`)으로 이것만 실행되게
- [x] `deploy/backup.sh` — `pg_dump | gzip | gpg --symmetric`(암호 = VM `.env`) → Oracle Object Storage(S3 호환), 7일·4주 보관, 실패 시 메일 대신 healthchecks 무료 핑 또는 로그. VM cron 예시
- [x] `deploy/restore.sh` — 백업 하나를 새 DB에 복원
- [x] `deploy/compose.e2e.yml`은 **S-11 소유**(여기서 만들지 않음)
- [x] `deploy/README.md` 런북: VM 처음 설정(Docker 설치, iptables 80·443, DuckDNS 갱신 cron, `.env` 작성, 첫 `up`), 배포·되돌리기, 백업·복원 리허설, 디스크·로그 확인, 집 PC(WSL2) 플랜 B 차이
- [ ] 로컬 확인: `docker compose -f deploy/compose.prod.yml` 을 맥에서 띄워(`API_HOST=localhost`) `/healthz` 200, 백업 → 복원 왕복

## 완료 기준
- [x] 위 로컬 확인 결과를 진행 기록에(못 한 것과 이유 포함 — 기동 확인은 S-50으로)
- [x] `bash docs/migration/status.sh diff S-07` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 사용자 확인
- [ ] (S-50) Oracle VM에서 런북대로 따라 했을 때 막힌 곳이 없다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — `server/package.json`: `prisma`를 devDependencies → dependencies로 옮기면 Dockerfile에서 `npm prune --omit=dev`를 해 이미지를 수백 MB 줄일 수 있다(S-01 소유)

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · 운영 파일 — 로컬 기동 확인은 못 함(Docker 없음)

**한 일**
- `server/Dockerfile`: `node:22-slim` 3단(base에 openssl → build에서 `npm ci`(postinstall로 Prisma 생성) + `nest build` → 실행). root 아닌 `node` 사용자. 마이그레이션은 같은 이미지로 `npx prisma migrate deploy`
- `deploy/compose.prod.yml`: caddy(80·443, 인증서 볼륨, `deploy/site` → `/srv`) + api(`ghcr.io/dwhddnjs/augmentlab-server:${API_TAG}`, `.env`, DATABASE_URL은 compose가 조립) + postgres:17(바깥 포트 없음). 셋 다 `unless-stopped`, 로그 10MB×3
- `deploy/Caddyfile`: `{$API_HOST}` → `api:3000`, HSTS·nosniff·DENY·no-referrer, `/google*.html`은 `/srv`에서. **접근 로그를 아예 안 남긴다**(토큰·구글 code가 실릴 수 있어서. Caddy는 Authorization을 기본으로 가리기도 한다)
- `deploy/deploy.sh <sha>`: sha 모양 검사(SSH 강제 명령의 `SSH_ORIGINAL_COMMAND`도 받음) → pull → migrate → `up -d api` → 컨테이너 안에서 `/healthz` 30초 → 실패면 `.deployed-tag`의 이전 태그로
- `deploy/backup.sh`: `pg_dump -Fc`(압축 형식이라 gzip 대신) → `gpg --symmetric AES256`(암호는 파일 디스크립터로, ps에 안 보이게) → `amazon/aws-cli` 컨테이너로 Object Storage `daily/`·`weekly/`(일요일). 보관 기간은 버킷 수명 주기 규칙(7일·28일)이 지운다. 선택 `HEALTHCHECK_URL` 핑
- `deploy/restore.sh <파일> [DB]`: 새 DB(기본 `augmentlab_restore`)에 복원하고 사용자·빌드 수를 찍는다. 운영 DB 이름은 거부
- `deploy/.env.example`(선택값은 주석 — 빈 값이면 서버가 부팅을 거부한다), `deploy/README.md` 런북(VM 처음 설정·SSH 강제 명령 키·Search Console 파일·배포/되돌리기·로그/디스크·백업/월 1회 내려받기·복원·집 PC 차이)

**확인한 것 / 못 한 것**
- `bash -n` 세 스크립트 통과, compose YAML 파싱 통과, `.env.example`을 bash로 읽어 값이 맞게 들어오는지 확인
- Dockerfile 빌드(amd64)는 PR #292의 `ci-server`에서 통과(이미지 빌드 약 30초). arm64는 S-09 배포 워크플로가 ARM 러너로 처음 빌드한다
- **못 함: 맥에서 `compose.prod.yml` 기동·`/healthz`·백업→복원 왕복** — 이 맥에 Docker가 없다. Docker를 설치한 뒤(또는 S-50에서 VM에서) 런북 §1·§4·§5대로 한 번 돌려 보고 이 줄을 채운다

**주의점**
- 이미지에 dev 의존성까지 실린다(prisma CLI가 devDependencies). 승격 후보 참고
- 마이그레이션은 되돌리지 않으므로 스키마 변경은 "추가만" 규칙(런북 §2)
- 이미지 이름 `ghcr.io/dwhddnjs/augmentlab-server`는 S-09가 같은 이름으로 올려야 한다

**사용자가 볼 것**
- 없음(VM에서 따라 하기는 S-50)

