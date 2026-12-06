---
id: W-02a
title: 데이터 모델·로딩 + 텍스트
wave: W0
status: doing
depends: W-00
owns: web/src/core/data/, web/src/core/text/
spec: data.md §1~§5, storage.md §2.1
rn: src/lib/{ddragon,hangul,augment-text,arrays}.ts, src/features/headliners/marked.ts, src/features/*/data/
app: I-02a, I-02b
---

# W-02a 데이터 모델·로딩 + 텍스트

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
`data/*.json`을 타입 있는 모델로 읽고, 검색·텍스트 정리 함수를 옮긴다.

## 체크리스트
- [x] 모델 타입(증강·챔피언·스킬·헤드라이너·아이템·티어리스트·version) + `BuildHeadliner` 타입과 `parseBuildHeadliner`
- [ ] 로케일 청크 로딩(W-00이 정한 시그니처) + 파생 인덱스
- [ ] DDragon·CDragon URL과 폴백 체인(data.md §3)
- [ ] `cleanAugmentDescription`·헤드라이너 마크업·치환자(data.md §4) + 골든 테스트
- [ ] 초성 검색 `matchName`(data.md §5) + 골든 테스트
- [ ] 저장소 `data/` JSON 정합성 테스트(네이티브 테스트와 같은 검사)

## 완료 기준
- [ ] `npm --prefix web run build && npm --prefix web test` 통과
- [ ] `bash docs/migration/status.sh diff W-02a` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
