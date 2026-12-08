# 빌드 동기화 명세

로그인한 기기들이 같은 `builds:v1`을 갖게 한다. 엔드포인트 모양은 `api.md` §1 동기화.
**공용 시나리오 표**: `sync-cases.json` — iOS·Android·웹 단위 테스트가 같은 파일을 읽어 §3 순수 함수를 검사한다.

## 0. 왜 단순한가

- 빌드는 **만들기·지우기만** 있고 수정이 없다(`storage.md` §2). 같은 id = 같은 내용. 그래서 "어느 쪽 수정이 이기나" 같은 충돌이 없다.
- 기기는 "서버와 마지막으로 맞춘 빌드 id 집합(`synced`)"을 기억한다. 지금 로컬과 비교하면 보낼 것이 나온다:
  - `puts` = 로컬 − synced → 이 기기에서 새로 생긴 빌드(만들기·백업 복원)
  - `dels` = synced − 로컬 → 이 기기에서 지운 빌드(삭제·초기화·복원으로 사라짐)
- "보낼 목록"을 따로 저장하지 않는다. 실패하면 다음 기회에 다시 비교하면 된다.

## 1. 기기에 저장하는 것

키 `sync:state`(작은 값 저장소, 백업 `.alab` 대상 아님):
```json
{ "userId": "uuid", "cursor": 42, "synced": ["mf3k2x1a-4h7k2p", "…"] }
```
- 없거나 깨졌으면 `{userId: 지금 사용자, cursor: 0, synced: []}`로 본다.
- 로그아웃·401·탈퇴 때 지운다. **빌드는 지우지 않는다**(`auth.md` §6).

## 2. 서버 규칙 (`POST /v1/sync`, 한 트랜잭션)

1. `SELECT build_rev FROM users WHERE id = $1 FOR UPDATE` — 같은 사용자의 sync는 줄을 선다(동시 요청에서 변경을 놓치지 않게).
2. `cursor > build_rev`(서버 DB를 백업에서 되돌린 경우) → 아무것도 적용하지 않고 `{reset: true, cursor: build_rev, changes: [], rejected: []}`.
3. `puts` 검사 — 통과 못 하면 `rejected`에 넣고 건너뛴다.
   | code | 조건 |
   |---|---|
   | `invalid` | 객체가 아님 · `id`가 1~64자 문자열이 아님 · `createdAt`이 문자열이 아님 |
   | `too_large` | JSON 직렬화 8KB 초과 |
   | `limit` | 살아 있는 빌드가 2,000개 이상 |
4. `puts` 적용: 없으면 넣는다 / 지운 표시가 있으면 **되살린다** / 살아 있으면 그대로(불변이라 내용 비교 안 함). 넣거나 되살릴 때마다 `build_rev += 1`, 그 행 `rev = build_rev`. `payload`는 받은 JSON 그대로(모르는 필드 보존).
5. `dels` 적용: 살아 있으면 `deleted_at = now`, `payload = null`, `rev = ++build_rev` / 없거나 이미 지웠으면 무시(모르는 id로 지운 표시를 만들지 않는다).
6. `changes` = `rev > cursor`인 행, `rev` 순. 단 **이번 요청이 방금 바꾼 id는 뺀다**(되돌려 보낼 필요 없음). `cursor = 0`이면 지운 표시는 빼고 살아 있는 것만.
7. 응답 `cursor = build_rev`.
- 지운 표시는 지우지 않는다(행이 작다). 오래 꺼져 있던 기기도 언제든 삭제를 전달받는다.
  나중에: 지운 표시가 사용자당 수만 개가 되면 오래된 것을 정리하고, 그보다 오래된 cursor는 `reset`으로 처리한다.

## 3. 기기 규칙 — 순수 함수 2개

### 3.1 `prepareSync(local, state, userId, maxPuts = 200)`
입력 `local = {builds: SavedBuild[](저장소 순서 = 최신순), readFailed, corrupt}`.
- `corrupt` = 원문이 있는데 JSON 배열로 읽히지 않음(깨진 JSON). `"[]"`는 corrupt가 아니다(사용자가 다 지운 것).

| 조건 | 결과 |
|---|---|
| `state.userId ≠ userId` 또는 state 없음 | state를 `{userId, 0, []}`로 바꾸고 계속 |
| `readFailed` | `skip` — 아무것도 보내지 않는다(기기 잠김 등, 나중에 다시) |
| `corrupt` | `send {cursor: 0, puts: [], dels: []}` + state를 `{userId, 0, []}`로 → 서버의 빌드를 전부 받아 복구 |
| 그 밖 | `send {cursor: state.cursor, puts: (로컬 − synced) 앞에서 maxPuts개, dels: synced − 로컬}`. 남은 put이 있으면 `more: true` |

- 보낼 것이 없어도 보낸다(받을 게 있을 수 있다).
- corrupt를 그냥 진행하면 "로컬 0개 = 전부 지움"으로 읽혀 **모든 기기에서 빌드가 사라진다**. 이 줄이 그걸 막는다.

### 3.2 `applySync(state, request, response, localNow)`
`localNow` = 응답을 받은 시점에 **다시 읽은** 로컬 빌드 id(요청 뒤에 사용자가 만들거나 지웠을 수 있다).
결과 = `{merge: {puts: SavedBuild[], dels: id[]}, state, again}`.

1. `response.reset` → `merge` 없음, state = `{userId, 0, []}`, `again = true`(곧바로 한 번 더 → 합집합).
2. `synced`에서 시작해서:
   - `request.puts` 중 받아들여진 것과 `rejected`인 것 → synced에 넣는다(거부된 것도 넣어야 무한 재시도가 없다).
   - `request.dels` → synced에서 뺀다.
3. `changes`를 순서대로:
   | change | 조건 | merge | synced |
   |---|---|---|---|
   | `{id, deleted: true}` | – | 로컬에 있으면 `dels`에 | 뺀다 |
   | `{id, build}` | 로컬 파서가 버리는 빌드(모르는 모드 등) | 없음 | **넣지 않는다** |
   | `{id, build}` | 로컬에 없고 **이전 synced에 있었음** = 요청 뒤에 사용자가 지운 것 | 없음(되살리지 않는다) | 그대로 둔다 → 다음 sync가 지운다 |
   | `{id, build}` | 로컬에 없음 | `puts`에(id·createdAt 그대로) | 넣는다 |
   | `{id, build}` | 로컬에 있음 | 없음 | 넣는다 |
4. state = `{userId, cursor: response.cursor, synced}`. `again = request.more`.

### 3.3 적용 순서 (데이터를 잃지 않는 순서)
1. `BuildStore.merge(puts, dels)` — 기존 `readForWrite`·`commit`(실패 시 롤백)을 그대로 거친다. 실패하면 **state를 쓰지 않고** 끝(다음 sync가 같은 changes를 다시 받는다).
2. 그다음 `sync:state`를 쓴다.
- 반대 순서로 하다 중간에 앱이 죽으면 "synced엔 있는데 로컬엔 없음" = 삭제로 읽혀 서버에서 지워진다.

`BuildStore.merge(puts, dels)`: 서버에서 온 빌드를 **id·createdAt 그대로** 넣고(이미 있으면 건너뜀), dels를 뺀 뒤 최신순 정렬로 한 번에 쓴다. 기존 `save`는 새 id를 만들어서 이 용도로 못 쓴다.

## 4. 언제 보내나

| 계기 | 앱 | 웹 |
|---|---|---|
| 로그인 직후 | 바로 | 바로 |
| 빌드 저장소가 바뀜 | 2초 디바운스(여러 번 바뀌면 한 번) | 같음 |
| 앞으로 나옴 | 마지막 sync 후 30초 지났으면 | 탭이 다시 보이면(`visibilitychange`), 30초 규칙 같음 |
| 뒤로 감 | 보낼 것(puts·dels)이 있을 때만. iOS `beginBackgroundTask`, Android `onStop`에서 시작 | 보낼 것이 있을 때만 `fetch(…, {keepalive: true})` |
| `again = true` | 바로 한 번 더(최대 20번 연속) | 같음 |

- 한 번에 하나만 돈다. 도는 중에 계기가 오면 끝난 뒤 한 번 더. 웹은 탭끼리도 겹치지 않게 `navigator.locks.request('augmentlab-sync', …)`.
- 실패: 네트워크 오류·5xx → 아무것도 바꾸지 않고 다음 계기에 다시. 429 → `Retry-After`가 지날 때까지 계기를 무시. 401 → 로컬 로그아웃(`auth.md` §6).
- 하루 요청 수는 사용자당 수~수십 번이다(바뀔 때 + 앞으로 나올 때만).

## 5. 사용자에게 보이는 것

- 데이터 관리 화면: 로그인 중이면 "복원"·"초기화" 확인 문구에 **"계정의 모든 기기에 적용됩니다"**를 더한다(복원·초기화로 사라진 빌드는 dels로 퍼진다).
- 마이페이지 계정 행: 로그인 이메일, "마지막 동기화 n분 전"(선택).
- 동기화 실패를 팝업으로 알리지 않는다(다음 계기에 다시 하니까).

## 6. 서버 통합 테스트가 볼 것 (S-06)

- 두 기기 왕복: A put → B 받음 → B del → A 받음
- 동시 sync 2개(같은 사용자, `Promise.all`)에서 변경을 놓치지 않음 — cursor가 겹치지 않는다
- 지운 빌드를 put → 되살아남
- `cursor > build_rev` → reset, 아무것도 적용 안 됨
- 거부 3종(invalid·too_large·limit)
- `cursor = 0`이면 지운 표시가 안 나옴
- 이번 요청이 바꾼 id는 changes에 없음
- 다른 사용자의 빌드는 절대 안 보임
- 탈퇴하면 빌드 행이 cascade로 사라짐
