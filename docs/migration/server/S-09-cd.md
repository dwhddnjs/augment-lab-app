---
id: S-09
title: CD — main에 들어가면 서버·웹 자동 배포
wave: S2
status: done
depends: S-07, S-08, W-73
owns: .github/workflows/deploy-
spec: docs/server/cicd.md, docs/server/deploy.md
---

# S-09 CD — main에 들어가면 서버·웹 자동 배포

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
main에 머지되면 사람 손 없이 배포된다. 웹 배포가 곧 게임 데이터 발행이다.

## 체크리스트
- [x] `deploy-web.yml` — main push, 경로 `web/**`·`data/**`. `npm --prefix web ci` → `npm --prefix web run build`(W-73 발행 포함) → `wrangler pages deploy --branch main`(Cloudflare 토큰·계정 ID). 끝나면 `manifest.json`의 `releaseId`가 이 커밋인지 확인
- [x] `deploy-server.yml` — main push, 경로 `server/**`·`deploy/**`. `ubuntu-24.04-arm` 러너에서 이미지 빌드 → GHCR(`ghcr.io/<소유자>/augmentlab-api:<sha>`, `packages: write`만) → SSH(강제 명령 키)로 `deploy.sh <sha>` → `/healthz` 확인
- [x] 두 워크플로 모두 `environment: production`(main 브랜치만 허용), `concurrency: deploy-<이름>`(겹쳐 돌지 않게), 외부 action SHA 고정
- [x] 웹 README §배포에 "수동 `npm run deploy` 금지 — CD로만"을 적을 내용을 승격 후보로(웹 README는 S-00 이후 직렬 소유)
- [x] 실패 알림: 워크플로 실패 메일(GitHub 기본) — 따로 만들지 않는다

## 완료 기준
- [ ] (사용자가 Secrets를 넣은 뒤) 수동 실행으로 웹 배포 1회 성공, 서버는 VM이 준비되면 S-50에서
- [x] `bash docs/migration/status.sh diff S-09` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 사용자 확인
- [ ] GitHub Actions 탭에서 배포 기록이 보이고, 실패하면 메일이 온다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — `docs/migration/web/README.md` §배포(W-52 기록 포함): "수동 `npm run deploy` 금지 — main 머지 → `deploy-web.yml`로만. 급하면 Actions 탭 Run workflow"
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — `docs/server/setup-accounts.md` §6: `production` 환경에 Secret `DEPLOY_KNOWN_HOSTS`(`ssh-keyscan -t ed25519 <호스트>` 결과)와 Variable `API_URL`(`https://<이름>.duckdns.org`) 추가. `DEPLOY_HOST`는 `호스트` 또는 `사용자@호스트`(없으면 `ubuntu@`)
- ✅ 반영됨(2026-12-09, `infra/server-promote`) — `deploy/deploy.sh`(S-07): VM의 `deploy/` 파일(compose·Caddyfile)은 CD가 갱신하지 않는다 — 이미지 태그만 바꾼다. `deploy/**` 변경을 VM에 반영하려면 deploy.sh 앞에 `git -C .. pull --ff-only`를 넣거나 런북에 "deploy/ 바뀌면 VM에서 git pull" 한 줄

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help
- 한 일: `deploy-web.yml`(main push `web/**`·`data/**`·Android 에셋 경로 → build(W-73 발행 포함) → `wrangler pages deploy --branch main --commit-hash` → 운영 manifest `releaseId` = `git rev-parse --short=12 HEAD`를 2분까지 확인). `deploy-server.yml`(`ubuntu-24.04-arm`에서 `docker build`·push `ghcr.io/dwhddnjs/augmentlab-server:<sha>`(compose.prod.yml 이름, `packages: write`는 이미지 잡만) → `production` 환경 잡이 SSH로 `<sha>` 전송(강제 명령 = deploy.sh, 실패 시 deploy.sh가 되돌리고 non-zero) → `vars.API_URL`이 있으면 바깥 `/healthz`). 둘 다 `workflow_dispatch`, `concurrency: deploy-<이름>`(취소 안 하고 줄 세움), 기본 권한 읽기, action SHA 고정(ci-*와 같은 SHA), 외부 action은 checkout·setup-node뿐(GHCR·SSH는 CLI).
- 주의점: 이미지는 arm64만(`ponytail:` — 플랜 B amd64는 잡 추가). GHCR 첫 push는 **비공개 패키지**로 생긴다 → VM에서 `docker login ghcr.io`(read:packages PAT) 하거나 패키지를 공개로. `DEPLOY_KNOWN_HOSTS`가 없으면 첫 접속 키를 믿고 경고만(강제 명령 키라 MITM이 얻는 건 가짜 배포뿐). Pages 프로젝트는 W-52에서 이미 있음(`wrangler.toml` name `augmentlab`).
- 검증: YAML 파싱만(로컬에 actionlint 없음). 실제 실행은 main 머지 + Secrets 뒤 — 완료 기준 첫 항목은 사용자 확인으로 남김.
- 사용자가 볼 것: Secrets(`CLOUDFLARE_API_TOKEN`·`CLOUDFLARE_ACCOUNT_ID`·`DEPLOY_SSH_KEY`·`DEPLOY_HOST`·선택 `DEPLOY_KNOWN_HOSTS`)를 `production` 환경에 넣고 Actions → deploy-web → Run workflow(main).

