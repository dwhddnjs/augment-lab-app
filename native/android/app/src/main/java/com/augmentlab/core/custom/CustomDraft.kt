package com.augmentlab.core.custom

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.Item
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.items.ItemFilter
import com.augmentlab.core.text.matchName
import java.text.Collator
import java.util.Locale

/**
 * 커스텀 화면의 상태와 규칙 (RN `use-custom-draft.ts`). spec/custom.md §3.
 *
 * 뽑기가 없는 샌드박스라 라운드·리롤이 없다. 칼바람 풀 전체를 필터·정렬해 펼치고,
 * 사용자가 담은 것만 `picked`(증강) / `items`(아이템)에 쌓는다. 헤더 토글(`target`)로 둘을 갈아끼우고 검색어를 함께 쓴다.
 *
 * 불변 값이다 — 화면은 `var draft by remember { mutableStateOf(CustomDraft(id)) }`로 들고 바뀐 값을 다시 넣는다.
 * 클릭 핸들러는 항상 최신 `draft`를 읽으므로 연타해도 중복·정원이 정확하다(RN의 스냅샷+prev 이중 판정이 필요 없다).
 * 단순 설정(`tier`·`itemFilter`·`query`·`sort`·`quickMode`·`championId`)은 `copy`로 바꾼다 — 챔피언을 바꿔도 담은 것은 유지된다.
 * 데이터(`GameData`)는 로케일 따라 바뀌므로 들고 있지 않고 계산할 때 받는다.
 * 저장 중 표시·저장 호출·이동은 화면(A-29d) 몫이다 — 여기는 `savePayload`로 저장할 수 있는지와 무엇을 저장할지만 정한다.
 */
data class CustomDraft(
    val championId: String,
    val target: PickTarget = PickTarget.Augment,
    /** null = 전체 희귀도 */
    val tier: Rarity? = null,
    val itemFilter: ItemFilter = ItemFilter.all[0],
    val query: String = "",
    val sort: SortKey = SortKey.Default,
    val quickMode: Boolean = false,
    val picked: List<Augment> = emptyList(),
    val items: List<Item> = emptyList(),
) {
    enum class SortKey { Default, Name, Rarity }
    /** 왼쪽 목록이 펼친 것 = 담기는 곳 */
    enum class PickTarget { Augment, Item }
    /** 화면이 이걸 보고 햅틱을 고른다. */
    enum class AddResult { Added, Duplicate, Full }

    /** 데이터에 없는 id로 들어올 수 있어(딥링크·복원) null이 정상 상태다. */
    fun champion(data: GameData): Champion? = data.championsById[championId]

    /** 증강 목록: 희귀도 && 이름 검색 → 정렬. 기본 정렬은 풀 순서 그대로. `sortedWith`는 안정 정렬(JS `sort`와 같다). */
    fun list(data: GameData): List<Augment> {
        val filtered = data.augmentPool.filter { (tier == null || it.rarity == tier) && matchName(it.name, query) }
        return sortAugments(filtered, sort, data.locale)
    }

    /** 아이템은 진열 순서가 곧 상점 순서라 `sort`를 태우지 않는다. */
    fun itemList(data: GameData): List<Item> = data.itemPool.filter { itemFilter.matches(it) && matchName(it.name, query) }

    val pickedIds: Set<String> get() = picked.mapTo(mutableSetOf()) { it.id }
    val itemIds: Set<String> get() = items.mapTo(mutableSetOf()) { it.id }

    /** 검색어도 비운다 — 증강 검색어가 아이템 목록을 "결과 없음"으로 만든다. */
    fun toggleTarget() = copy(target = if (target == PickTarget.Augment) PickTarget.Item else PickTarget.Augment, query = "")

    fun add(augment: Augment): Pair<CustomDraft, AddResult> = when {
        augment.id in pickedIds -> this to AddResult.Duplicate
        picked.size >= MAX_AUGMENTS -> this to AddResult.Full
        else -> copy(picked = picked + augment) to AddResult.Added
    }

    fun addItem(item: Item): Pair<CustomDraft, AddResult> = when {
        item.id in itemIds -> this to AddResult.Duplicate
        items.size >= Item.MAX_PER_BUILD -> this to AddResult.Full
        else -> copy(items = items + item) to AddResult.Added
    }

    fun remove(id: String) = copy(picked = picked.filter { it.id != id })
    fun removeItem(id: String) = copy(items = items.filter { it.id != id })

    /** 휴지통 = 선택 초기화. 증강·아이템을 함께 비운다. */
    fun clear() = copy(picked = emptyList(), items = emptyList())

    /**
     * 저장할 내용. null = 저장 불가(챔피언을 못 찾았거나 아무것도 안 담음) → 화면이 "저장할 내용이 없어요".
     * 저장 버튼에 비활성 상태가 없어서 여기서 막는다 — 안 막으면 되살릴 수 없는 빈 빌드가 목록 맨 위에 쌓인다.
     */
    fun savePayload(data: GameData): SavePayload? =
        if (champion(data) == null || (picked.isEmpty() && items.isEmpty())) null
        else SavePayload(championId, picked.map { it.id }, items.map { it.id })

    /**
     * RN `saveBuild({ mode: 'aram', custom: true, championId, augmentIds, itemIds })` — 헤드라이너·transmutedIds 없음.
     * 화면: `store.save(p.championId, p.augmentIds, p.itemIds, custom = true)`. throw면 실패 문구.
     */
    data class SavePayload(val championId: String, val augmentIds: List<String>, val itemIds: List<String>)

    companion object {
        /** 한 빌드에 담는 증강 수. 아이템은 `Item.MAX_PER_BUILD`(6). */
        const val MAX_AUGMENTS = 5

        /** 티어순 정렬 기준 — 높은 등급이 위로 */
        private val rarityRank = mapOf(Rarity.Prismatic to 0, Rarity.Gold to 1, Rarity.Silver to 2)

        internal fun sortAugments(list: List<Augment>, sort: SortKey, locale: AppLocale): List<Augment> {
            // JS `localeCompare(b, locale)` 대응. Android 기기의 `java.text.Collator`는 ICU 기반이다.
            val collator = Collator.getInstance(Locale.forLanguageTag(locale.name))
            val byName = compareBy<Augment, String>(collator::compare) { it.name }
            return when (sort) {
                SortKey.Default -> list
                SortKey.Name -> list.sortedWith(byName)
                SortKey.Rarity -> list.sortedWith(compareBy<Augment> { rarityRank.getValue(it.rarity) }.then(byName))
            }
        }
    }
}
