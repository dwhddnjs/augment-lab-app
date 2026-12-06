# 데이터 갱신 — Node 22.18+ 만 있으면 된다(설치할 패키지 없음. .ts는 node가 타입만 지우고 바로 실행한다).
NODE := node --disable-warning=ExperimentalWarning

data-refresh:     # DDragon 최신 챔피언·아이템·스킬 → data/, 아이템 stats 재파싱, 검수 페이지(docs/index.html) 재생성
	$(NODE) scripts/fetch-data/fetch-ddragon.ts
	$(NODE) scripts/fetch-data/fetch-champion-spells.ts
	$(NODE) scripts/parse-item-stats.mjs
	$(NODE) scripts/gen-data-check.mjs

data-item-stats:  # 아이템 설명의 <stats> → stats 재생성 (data-refresh가 이어서 실행)
	$(NODE) scripts/parse-item-stats.mjs

data-tierlist:    # 칼바람 티어리스트 → data/tierlist*.json (3~5분)
	$(NODE) scripts/fetch-data/fetch-tierlist.ts

.PHONY: data-refresh data-item-stats data-tierlist
