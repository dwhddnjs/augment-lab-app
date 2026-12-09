package com.augmentlab.infra.images

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.RepoData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// RN `allUrls`와 전체 비교(473개·순서·체인)는 A-05 진행 기록에 적은 방법으로 한 번 했다.
// 여기서는 데이터 갱신에도 깨지지 않는 모양만 지킨다.
class PrewarmChainsTest {
    private val data = RepoData.gameData(AppLocale.ko)
    private val chains = prewarmChains(data)

    @Test fun mapSemantics() {
        val out = dedupeByFirst(listOf(listOf("a", "1"), emptyList(), listOf("b"), listOf("a", "2")))
        assertEquals(listOf(listOf("a", "2"), listOf("b")), out) // 자리는 처음, 값은 마지막, 빈 체인 버림
    }

    @Test fun firstUrlsUniqueAndNoEmpty() {
        assertTrue(chains.all { it.isNotEmpty() })
        assertEquals(chains.size, chains.map { it[0] }.toSet().size)
    }

    @Test fun segmentOrder() {
        // 증강(다단 체인) → 챔피언 → 역할 6 → 아이템 순. 뒤 세 묶음은 1개짜리 체인이고 개수·순서가 원본 그대로다.
        val tail = data.champions.map { data.cdn.championSquareUrl(it.imageKey) } +
            listOf("fighter", "assassin", "mage", "tank", "marksman", "support")
                .map { "https://raw.communitydragon.org/latest/plugins/rcp-fe-lol-static-assets/global/default/npe-ft-role-icon-$it.png" } +
            data.itemPool.map { data.cdn.itemImageUrl(it.imageKey) }
        assertEquals(tail, chains.takeLast(tail.size).map { it.single() })
        // 증강: (데이터 iconUrl →) large → base → small
        assertTrue(chains.dropLast(tail.size).all { it.size == 3 || it.size == 4 && it[0].startsWith("https://augmentlab.pages.dev/") })
    }
}
