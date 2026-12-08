---
id: S-07
title: 운영 — Docker 이미지·compose·Caddy·백업·런북
wave: S2
status: todo
depends: S-01
owns: server/Dockerfile, server/.dockerignore, deploy/
spec: docs/server/deploy.md
---

# S-07 운영 — Docker 이미지·compose·Caddy·백업·런북

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
같은 상자(Docker)를 맥·Oracle·집 PC 어디서든 띄울 수 있게 한다. 서버 하나가 죽어도 데이터는 백업에서 살린다.

## 체크리스트
- [ ] `server/Dockerfile` — 멀티 스테이지(의존성 → 빌드 → `node:22-slim` 실행), `linux/arm64`·`amd64` 둘 다 빌드됨, root 아닌 사용자, `prisma migrate deploy`를 실행할 수 있는 별도 명령
- [ ] `deploy/compose.prod.yml` — `caddy`(80·443, 볼륨에 인증서) + `api`(GHCR 이미지 태그는 `.env`의 `API_TAG`) + `postgres:17`(바깥 포트 없음, 볼륨). 재시작 정책 `unless-stopped`, 로그 크기 제한
- [ ] `deploy/Caddyfile` — `{$API_HOST}` → `api:3000`, 보안 헤더, 접근 로그에 Authorization 안 남김, `/google*.html`(Search Console 소유 확인 파일)은 VM 폴더에서 정적으로
- [ ] `deploy/.env.example` — 필요한 값 목록(실제 값은 VM에만). 비밀값 설명
- [ ] `deploy/deploy.sh <태그>` — 이전 태그 기록 → pull → migrate → `up -d api` → `/healthz` 30초 대기 → 실패면 이전 태그로 되돌림. SSH 강제 명령(`authorized_keys`의 `command=`)으로 이것만 실행되게
- [ ] `deploy/backup.sh` — `pg_dump | gzip | gpg --symmetric`(암호 = VM `.env`) → Oracle Object Storage(S3 호환), 7일·4주 보관, 실패 시 메일 대신 healthchecks 무료 핑 또는 로그. VM cron 예시
- [ ] `deploy/restore.sh` — 백업 하나를 새 DB에 복원
- [ ] `deploy/compose.e2e.yml`은 **S-11 소유**(여기서 만들지 않음)
- [ ] `deploy/README.md` 런북: VM 처음 설정(Docker 설치, iptables 80·443, DuckDNS 갱신 cron, `.env` 작성, 첫 `up`), 배포·되돌리기, 백업·복원 리허설, 디스크·로그 확인, 집 PC(WSL2) 플랜 B 차이
- [ ] 로컬 확인: `docker compose -f deploy/compose.prod.yml` 을 맥에서 띄워(`API_HOST=localhost`) `/healthz` 200, 백업 → 복원 왕복

## 완료 기준
- [ ] 위 로컬 확인 결과를 진행 기록에
- [ ] `bash docs/migration/status.sh diff S-07` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 사용자 확인
- [ ] (S-50) Oracle VM에서 런북대로 따라 했을 때 막힌 곳이 없다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
