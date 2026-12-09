---
id: S-10
title: 데이터 크론 — 패치 일정표·감지·PR·자동 머지
wave: S2
status: done
depends: S-09
owns: .github/workflows/data-, scripts/data-watch/, scripts/fetch-data/
spec: data-release.md §4, .agents/skills/augment-check/SKILL.md
---

# S-10 데이터 크론 — 패치 일정표·감지·PR·자동 머지

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
라이엇 패치 일정에 맞춰(패치일 +1·+2·+7일) 새 데이터를 받아 PR을 만든다. 티어리스트만 바뀌면 자동 머지, 나머지는 사람이 확인한다.

## 체크리스트
- [x] `scripts/data-watch/patch-schedule.json` — 라이엇 공식 표 2026(26.01~26.24) 그대로 + `source` URL
- [x] `scripts/data-watch/schedule.ts` — `isRunDay(today, schedule) → {run, reason}`(D+1·D+2·D+7, 일정표 밖이면 목요일), `needsScheduleUpdate(today, schedule)`(마지막 날짜가 지났거나 30일 안). KST 기준 날짜 계산. 단위 테스트(연말·월말 넘김, 26.24 → 일정표 밖 목요일)
- [x] `scripts/data-watch/detect.ts` — DDragon `versions.json[0]` vs `data/version.json`, CDragon 증강 목록 해시 vs 저장된 해시 → 실행할 스크립트 목록. 단위 테스트(네트워크는 주입)
- [x] `scripts/fetch-data/` — `version.json.patch`를 DDragon 버전에서 유도(16.24.1 → 26.24, `fetch-tierlist.ts`의 +10 규칙과 같은 함수), `data/img/<id>.png`가 있는 증강은 `iconUrl` 채우기
- [x] `.github/workflows/data-sync.yml` — `schedule: '17 4 * * *'` + `workflow_dispatch`(입력 `force`). 첫 단계 `isRunDay` → 아니면 종료. Node 22 → detect → 스크립트 → 검사 + 검수 페이지 재생성 → 변경 없으면 종료 → 브랜치 `data/auto`(base main)에 커밋·push → PR 만들거나 갱신(본문: diff stat·검사 출력·새 증강 id) → 티어리스트만이면 자동 머지 예약(`gh pr merge --auto --merge`), 아니면 라벨 `data:review`
- [x] `needsScheduleUpdate`면 이슈 "다음 해 패치 일정표 갱신"(이미 열려 있으면 안 엶)
- [x] 토큰: PR·머지·이슈는 fine-grained PAT(`DATA_BOT_TOKEN`, 이 저장소만, contents·pull-requests·issues write). 외부 문자열은 `${{ }}`로 `run:`에 넣지 않고 env로
- [x] 외부 출처(위키·dtodo) 실패 → 멈추지 않고 PR 본문에 "미확인" + `data:review`
- [ ] 수동 실행 1회로 PR 생성 → CI가 그 PR에서 돈다(PAT 확인)

## 완료 기준
- [x] `node --test`(또는 vitest 없이 Node 내장 테스트)로 `scripts/data-watch` 테스트 통과 — 루트에 npm 패키지를 추가하지 않는다
- [ ] 수동 실행 결과(PR 번호)를 진행 기록에
- [x] `bash docs/migration/status.sh diff S-10` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 사용자 확인
- [ ] `data:review` PR이 왔을 때 무엇을 보고 고치면 되는지 PR 본문만 보고 알 수 있다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help
- 한 일:
  - `patch-schedule.json` — 라이엇 공식 표(페이지 갱신 2026-05-26) 26.01~26.24 그대로. 2027년은 아직 없음 → 지금 `needsScheduleUpdate`가 참이라 첫 크론이 "다음 해 패치 일정표 갱신" 이슈를 연다(의도대로)
  - `schedule.ts` `isRunDay`·`needsScheduleUpdate`·`kstToday`(CLI는 GITHUB_OUTPUT 형식, `FORCE=true`) / `detect.ts`(DDragon 버전·CDragon `augment-lists`+`cherry-augments` 해시 → 단계 목록, fetch 주입) / `sync.ts`(오케스트레이터: 단계 실행 → iconUrl → `check-augment-data`·`tidy --selftest`·`gen-data-check` → 스테이징 → PR 본문·`changed`/`review`)
  - `fetch-data/patch.ts` `patchFromVersion`(16.24.1 → 26.24, **부 번호 두 자리**: 16.1.1 → 26.01 — 라이엇 표기). `fetch-ddragon`이 `version.json.patch`를 이제 직접 올리고, `fetch-tierlist`도 같은 함수
  - `fetch-data/augment-icon-urls.ts` — `data/img/<id>.png` ↔ `iconUrl`(`https://augmentlab.pages.dev/data/v1/img/<id>.png`, iconPath 바로 뒤), 파일이 없어지면 뺀다
  - `data-sync.yml`(크론 `17 4 * * *` + 수동 `force`) · `data-watch-test.yml`(PR에서 `node --test`, 패키지 없음)
- 주의점:
  - 상태 `scripts/data-watch/state.json`(증강 해시)은 처음엔 없다 → 첫 실행은 증강 파이프라인까지 돈다. 증강 단계가 성공했을 때만 해시를 쓴다(실패면 다음 수집일에 다시)
  - 자동 머지 조건 = 바뀐 파일이 `data/tierlist*.json`·`state.json`뿐 + 미확인 없음. `tierlist.json`은 `generatedAt`만 바뀌면 되돌린다(빈 PR 방지)
  - **열린 `data:review` PR은 덮지 않는다** — 브랜치를 main에서 새로 만들기 때문에 사람이 고친 걸 지운다. 대신 코멘트만 남긴다
  - 외부 실패는 단계 단위로 잡아 "미확인: <단계>: <stderr 첫 오류 줄>" + `data:review`. 감지(versions.json 등) 자체가 실패하면 워크플로 실패 → GitHub 메일
  - 크론(`schedule`)은 기본 브랜치(main)의 워크플로만 돈다 → dev→main 승격 뒤부터 동작
- 로컬 확인(맥, 실제 네트워크, 결과는 되돌림): 1회차 — DDragon 16.24.1 감지 → 챔피언·아이템·스킬·티어리스트 갱신, 증강 단계는 CDragon map30(20MB) 다운로드가 끊겨 "미확인"으로 이어 감(설계대로). 2회차 — 세 단계 모두 성공, 13파일 변경(증강 개수 323/233/90 그대로, 새 증강 0), `review=true`. 테스트 `node --test` 12개 통과
- 사용자가 볼 것: 저장소 Secret `DATA_BOT_TOKEN`(setup-accounts §6-2), Allow auto-merge, main 보호 규칙 필수 체크 → main 승격 뒤 Actions → data-sync → Run workflow 1회 → PR이 열리고 CI가 도는지. (남은 체크 "수동 실행 1회"·"PR 번호 기록"은 그때)

