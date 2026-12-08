---
id: S-10
title: 데이터 크론 — 패치 일정표·감지·PR·자동 머지
wave: S2
status: todo
depends: S-09
owns: .github/workflows/data-, scripts/data-watch/, scripts/fetch-data/
spec: data-release.md §4, .agents/skills/augment-check/SKILL.md
---

# S-10 데이터 크론 — 패치 일정표·감지·PR·자동 머지

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
라이엇 패치 일정에 맞춰(패치일 +1·+2·+7일) 새 데이터를 받아 PR을 만든다. 티어리스트만 바뀌면 자동 머지, 나머지는 사람이 확인한다.

## 체크리스트
- [ ] `scripts/data-watch/patch-schedule.json` — 라이엇 공식 표 2026(26.01~26.24) 그대로 + `source` URL
- [ ] `scripts/data-watch/schedule.ts` — `isRunDay(today, schedule) → {run, reason}`(D+1·D+2·D+7, 일정표 밖이면 목요일), `needsScheduleUpdate(today, schedule)`(마지막 날짜가 지났거나 30일 안). KST 기준 날짜 계산. 단위 테스트(연말·월말 넘김, 26.24 → 일정표 밖 목요일)
- [ ] `scripts/data-watch/detect.ts` — DDragon `versions.json[0]` vs `data/version.json`, CDragon 증강 목록 해시 vs 저장된 해시 → 실행할 스크립트 목록. 단위 테스트(네트워크는 주입)
- [ ] `scripts/fetch-data/` — `version.json.patch`를 DDragon 버전에서 유도(16.24.1 → 26.24, `fetch-tierlist.ts`의 +10 규칙과 같은 함수), `data/img/<id>.png`가 있는 증강은 `iconUrl` 채우기
- [ ] `.github/workflows/data-sync.yml` — `schedule: '17 4 * * *'` + `workflow_dispatch`(입력 `force`). 첫 단계 `isRunDay` → 아니면 종료. Node 22 → detect → 스크립트 → 검사 + 검수 페이지 재생성 → 변경 없으면 종료 → 브랜치 `data/auto`(base main)에 커밋·push → PR 만들거나 갱신(본문: diff stat·검사 출력·새 증강 id) → 티어리스트만이면 자동 머지 예약(`gh pr merge --auto --merge`), 아니면 라벨 `data:review`
- [ ] `needsScheduleUpdate`면 이슈 "다음 해 패치 일정표 갱신"(이미 열려 있으면 안 엶)
- [ ] 토큰: PR·머지·이슈는 fine-grained PAT(`DATA_BOT_TOKEN`, 이 저장소만, contents·pull-requests·issues write). 외부 문자열은 `${{ }}`로 `run:`에 넣지 않고 env로
- [ ] 외부 출처(위키·dtodo) 실패 → 멈추지 않고 PR 본문에 "미확인" + `data:review`
- [ ] 수동 실행 1회로 PR 생성 → CI가 그 PR에서 돈다(PAT 확인)

## 완료 기준
- [ ] `node --test`(또는 vitest 없이 Node 내장 테스트)로 `scripts/data-watch` 테스트 통과 — 루트에 npm 패키지를 추가하지 않는다
- [ ] 수동 실행 결과(PR 번호)를 진행 기록에
- [ ] `bash docs/migration/status.sh diff S-10` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 사용자 확인
- [ ] `data:review` PR이 왔을 때 무엇을 보고 고치면 되는지 PR 본문만 보고 알 수 있다

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
