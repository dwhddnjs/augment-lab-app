package com.augmentlab.infra.images

import com.augmentlab.core.data.CHAMPION_TAGS
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.data.GameData

/**
 * 첫 설치 프리웜에서 받을 아이콘 목록(RN `use-image-prewarm` 의 `allUrls`). spec/app-shell.md §6.
 * 항목 하나가 폴백 URL 체인이다(증강만 여러 개, 나머지는 1개). android.* 를 쓰지 않는다 → JVM 테스트.
 *
 * 순서: 증강(드래프트가 첫 소비처라 맨 앞) → 챔피언 square → 역할 아이콘 → 칼바람 상점 아이템.
 * - 증강은 `modes`가 빈 것(미출시·삭제·클래식 전용)을 뺀다(RN `a.modes?.length`). 옛 빌드에서만 보이니 볼 때 받는다.
 * - 앱에 넣어 둔 증강 아이콘은 체인이 비어 있어 빠진다.
 */
fun prewarmChains(data: GameData): List<List<String>> = dedupeByFirst(
    data.augments.filter { it.modes.isNotEmpty() }.map { Cdn.augmentImageUrls(it.iconPath) } +
        data.champions.map { listOf(data.cdn.championSquareUrl(it.imageKey)) } +
        CHAMPION_TAGS.mapNotNull(Cdn::championClassIconUrl).map { listOf(it) } +
        data.itemPool.map { listOf(data.cdn.itemImageUrl(it.imageKey)) },
)

/** 빈 체인은 버리고, 첫 URL이 같은 체인은 하나로 — JS `Map`처럼 자리는 처음 것, 값은 마지막 것. */
internal fun dedupeByFirst(chains: List<List<String>>): List<List<String>> {
    val byFirst = LinkedHashMap<String, List<String>>()
    for (c in chains) if (c.isNotEmpty()) byFirst[c[0]] = c // LinkedHashMap은 덮어써도 자리를 유지한다
    return byFirst.values.toList()
}
