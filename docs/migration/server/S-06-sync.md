---
id: S-06
title: 빌드 동기화 API
wave: S1
status: todo
depends: S-01
owns: server/src/sync/, server/test/sync/
spec: sync.md §2·§6, api.md §1 동기화
---

# S-06 빌드 동기화 API

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §서버에서 다른 점을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`POST /v1/sync` 하나로 보내기와 받기를 같이 한다. 사용자 행 잠금으로 동시 요청에서도 변경을 놓치지 않는다.

## 체크리스트
- [ ] 요청 검증(zod): cursor ≥ 0 정수, puts ≤ 200, dels ≤ 2,000 문자열
- [ ] `sync.md` §2 1~7 그대로, 한 트랜잭션(`$transaction` + `SELECT … FOR UPDATE`)
- [ ] put 검사·거부 3종(`invalid`·`too_large`·`limit`) — 순수 함수 + 단위 테스트
- [ ] changes에서 이번 요청이 바꾼 id 제외, cursor 0이면 지운 표시 제외
- [ ] `sync.md` §6 통합 테스트 전부(특히 `Promise.all` 동시 2요청)
- [ ] 응답 시간: 빌드 2,000개 사용자 cursor 0 동기화가 로컬에서 1초 안(측정값을 진행 기록에)

## 완료 기준
- [ ] `npm --prefix server run typecheck && npm --prefix server test` 통과(단위 + 통합)
- [ ] 새 순수 함수마다 단위 테스트(정상·경계·거부), 새 API마다 통합 테스트(성공·인증 실패·입력 거부·속도 제한 해당 시)
- [ ] `bash docs/migration/status.sh diff S-06` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지(웹 README §멀티 세션 4)

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
