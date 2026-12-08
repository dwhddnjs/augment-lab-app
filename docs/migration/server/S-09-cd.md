---
id: S-09
title: CD — main에 들어가면 서버·웹 자동 배포
wave: S2
status: todo
depends: S-07, S-08, W-73
owns: .github/workflows/deploy-
spec: docs/server/cicd.md, docs/server/deploy.md
---

# S-09 CD — main에 들어가면 서버·웹 자동 배포

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
main에 머지되면 사람 손 없이 배포된다. 웹 배포가 곧 게임 데이터 발행이다.

## 체크리스트
- [ ] `deploy-web.yml` — main push, 경로 `web/**`·`data/**`. `npm --prefix web ci` → `npm --prefix web run build`(W-73 발행 포함) → `wrangler pages deploy --branch main`(Cloudflare 토큰·계정 ID). 끝나면 `manifest.json`의 `releaseId`가 이 커밋인지 확인
- [ ] `deploy-server.yml` — main push, 경로 `server/**`·`deploy/**`. `ubuntu-24.04-arm` 러너에서 이미지 빌드 → GHCR(`ghcr.io/<소유자>/augmentlab-api:<sha>`, `packages: write`만) → SSH(강제 명령 키)로 `deploy.sh <sha>` → `/healthz` 확인
- [ ] 두 워크플로 모두 `environment: production`(main 브랜치만 허용), `concurrency: deploy-<이름>`(겹쳐 돌지 않게), 외부 action SHA 고정
- [ ] 웹 README §배포에 "수동 `npm run deploy` 금지 — CD로만"을 적을 내용을 승격 후보로(웹 README는 S-00 이후 직렬 소유)
- [ ] 실패 알림: 워크플로 실패 메일(GitHub 기본) — 따로 만들지 않는다

## 완료 기준
- [ ] (사용자가 Secrets를 넣은 뒤) 수동 실행으로 웹 배포 1회 성공, 서버는 VM이 준비되면 S-50에서
- [ ] `bash docs/migration/status.sh diff S-09` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 사용자 확인
- [ ] GitHub Actions 탭에서 배포 기록이 보이고, 실패하면 메일이 온다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
