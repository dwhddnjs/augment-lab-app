---
id: W-73
title: 게임 데이터 발행 — /data/v1/ 매니페스트·해시 파일·헤더
wave: C1
status: done
depends: S-00
owns: web/scripts/emit-data-release.ts, web/scripts/emit-data-release.test.ts, web/scripts/check-dist.ts, web/package.json, web/public/_headers, web/e2e/data-release.spec.ts, web/src/core/data/, web/src/ui/image/
spec: data-release.md §1·§1.1
app: I-73, A-73
---

# W-73 게임 데이터 발행 — /data/v1/ 매니페스트·해시 파일·헤더

> 시작 전에 `docs/migration/README.md` §세션 규칙, `docs/migration/web/README.md` §웹에서 다른 점·§멀티 세션, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `web/<ID>`. 수정은 `owns` 경로와 이 파일만 한다. 새 npm 패키지 금지.

## 목표
웹 빌드가 앱용 게임 데이터를 함께 발행한다. 서버 코드 없이 Cloudflare CDN이 앱에 데이터를 준다.

## 체크리스트
- [x] `web/scripts/emit-data-release.ts` — `data/*.json` 15개 → `dist/client/data/v1/<sha256>.json` + `manifest.json`(`data-release.md` §1 형식, `releaseId` = `git rev-parse --short=12 HEAD`), `data/img/`가 있으면 `dist/client/data/v1/img/`로 복사. 하나라도 없거나 JSON이 아니면 실패
- [x] 단위 테스트: 매니페스트 모양, sha256·size가 파일과 일치, 같은 입력 → 같은 출력
- [x] `web/package.json` `build` 끝에 한 단계 추가(의존성 추가 없음)
- [x] `web/public/_headers` — manifest `no-cache`, 해시 파일 `immutable`, `img` 1주, 모두 `Access-Control-Allow-Origin: *`
- [x] `check-dist.ts` — 매니페스트 존재·15개 확인 추가(기존 페이지 수 검사 유지)
- [x] 증강 `iconUrl`(선택 필드) — 모델에 추가, 웹 증강 이미지 체인 맨 앞(기존 `cdn.test.ts` 골든 유지 — 표가 비면 결과 같음)
- [x] e2e(기존 설정): 빌드 결과를 `wrangler pages dev`로 띄워 `/data/v1/manifest.json` 200·헤더·해시 파일 200

## 사용자 확인
- [ ] (배포 뒤) `https://augmentlab.pages.dev/data/v1/manifest.json`이 열린다

## 완료 기준
- [x] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [x] 화면이 있으면 dev 서버에서 데스크톱·390 폭으로 한 번 보고 진행 기록에(웹 README §웹에서 다른 점)
- [x] 사용자 노출 문구는 `L10n({ko, en})`, 색·간격은 `design/tokens.css` 변수만
- [x] `bash docs/migration/status.sh diff W-73` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help
- 한 일: `emit-data-release.ts`(build 마지막에서 check-dist 앞) — `data/` 15개를 바이트 그대로 `dist/client/data/v1/<sha256>.json`, `manifest.json`(format 1, releaseId = `git rev-parse --short=12 HEAD`), `data/img/`가 있으면 `data/v1/img/`로. 빠짐·JSON 아님·version.json 값 없음이면 exit 1. check-dist가 매니페스트·15개 파일 존재를 본다. `_headers` 규칙, 증강 `iconUrl`(선택) → `cdn.ts` 표, `augmentImageUrls` 맨 앞.
- 공개 API: `emit-data-release.ts`의 `DATA_FILES`(15개 이름)·`buildRelease`·`emitRelease`·`ReleaseManifest` 타입(S-10이 재사용 가능). `cdn.ts` `registerAugmentIconUrls(augments)`(loadGameData가 부른다).
- 주의점: Cloudflare `_headers`는 겹치는 규칙의 값을 **합친다** — manifest는 `/data/v1/*.json`(immutable)에도 걸리므로 `! Cache-Control`로 떼고 `no-cache`를 다시 단다. ACAO는 `/data/v1/*` 한 곳에만(두 곳이면 `*, *`가 된다). e2e `data-release.spec.ts`가 wrangler에서 헤더 값을 정확히 본다(owns에 이 파일 추가).
- 화면 변경 없음(iconUrl은 데이터에 아직 없어 체인 결과 같음) → 브라우저 확인 생략.
- 검증: typecheck · test 55파일 296개 · build(check-dist: 데이터 15개 통과) · e2e 94 통과.
- 사용자가 볼 것: 배포 뒤 https://augmentlab.pages.dev/data/v1/manifest.json

