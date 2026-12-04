package com.augmentlab.core.custom

import com.augmentlab.core.custom.CustomDraft.AddResult
import com.augmentlab.core.custom.CustomDraft.PickTarget
import com.augmentlab.core.custom.CustomDraft.SortKey
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Item
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.RepoData
import com.augmentlab.core.items.ItemFilter
import com.augmentlab.core.text.matchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomDraftTest {
    private val ko = RepoData.gameData(AppLocale.ko)
    private val en = RepoData.gameData(AppLocale.en)
    private val champ = ko.champions.first().id
    private val augs = ko.augmentPool
    private val items = ko.itemPool

    /** 빠른 연타: 화면은 매번 최신 값에 add를 건다 — 같은 것 3번, 정원 초과 7번. */
    @Test fun rapidAddKeepsLimitAndNoDuplicates() {
        var d = CustomDraft(champ)
        val results = List(3) { d.add(augs[0]).also { d = it.first }.second }
        assertEquals(listOf(AddResult.Added, AddResult.Duplicate, AddResult.Duplicate), results)

        val more = augs.drop(1).take(7).map { a -> d.add(a).also { d = it.first }.second }
        assertEquals(List(5) { AddResult.Added } + List(2) { AddResult.Full }, more)
        assertEquals(augs.take(CustomDraft.MAX_AUGMENTS), d.picked)

        val itemResults = (items.take(8) + items[0]).map { i -> d.addItem(i).also { d = it.first }.second }
        assertEquals(List(6) { AddResult.Added } + List(2) { AddResult.Full } + AddResult.Duplicate, itemResults)
        assertEquals(Item.MAX_PER_BUILD, d.items.size)
    }

    @Test fun removeClearAndChampionChange() {
        var d = CustomDraft(champ)
        d = d.add(augs[0]).first.add(augs[1]).first.addItem(items[0]).first
        d = d.remove(augs[0].id).removeItem("nope")
        assertEquals(listOf(augs[1]), d.picked)
        assertEquals(listOf(items[0]), d.items)
        d = d.copy(championId = ko.champions[1].id)
        assertEquals(listOf(augs[1]), d.picked) // 챔피언을 바꿔도 담은 것 유지
        d = d.clear()
        assertTrue(d.picked.isEmpty() && d.items.isEmpty())
    }

    @Test fun toggleTargetClearsQuery() {
        val d = CustomDraft(champ, query = "abc").toggleTarget()
        assertEquals(PickTarget.Item, d.target)
        assertEquals("", d.query)
        assertEquals(PickTarget.Augment, d.toggleTarget().target)
    }

    @Test fun savePayload() {
        val d = CustomDraft(champ)
        assertNull("아무것도 안 담음", d.savePayload(ko))
        assertNull("챔피언 없음", CustomDraft("NoSuchChampion").add(augs[0]).first.savePayload(ko))
        assertEquals(
            CustomDraft.SavePayload(champ, emptyList(), listOf(items[0].id)),
            d.addItem(items[0]).first.savePayload(ko),
        )
    }

    @Test fun filtersAndSorts() {
        val d = CustomDraft(champ, tier = Rarity.Gold, query = augs.first { it.rarity == Rarity.Gold }.name.take(1))
        assertEquals(augs.filter { it.rarity == Rarity.Gold && matchName(it.name, d.query) }, d.list(ko)) // 기본 = 풀 순서
        val rarity = CustomDraft(champ, sort = SortKey.Rarity).list(ko).map { it.rarity }
        assertEquals(rarity.sortedBy { listOf(Rarity.Prismatic, Rarity.Gold, Rarity.Silver).indexOf(it) }, rarity)

        val boots = CustomDraft(champ, itemFilter = ItemFilter.all.last()).itemList(ko)
        assertEquals(items.filter { ItemFilter.all.last().matches(it) }, boots)
    }

    /**
     * 이름 순서 자체(JS `localeCompare`와 같은지)는 JVM에서 볼 수 없다 — JVM `java.text.Collator`는 ICU가 아니라
     * 한글/라틴 순서·공백 처리가 다르다. 기기(ICU)에서 확인할 골든은 작업 파일 진행 기록에 있다(A-41).
     * 여기서는 플랫폼과 무관한 규칙만 본다: 희귀도 묶음 안에서 이름순 = 이름 정렬의 부분 순서, 같은 이름은 원래 순서.
     */
    @Test fun sortRulesIndependentOfCollator() {
        val byName = CustomDraft.sortAugments(augs, SortKey.Name, AppLocale.ko)
        val byRarity = CustomDraft.sortAugments(augs, SortKey.Rarity, AppLocale.ko)
        for (r in listOf(Rarity.Prismatic, Rarity.Gold, Rarity.Silver)) {
            assertEquals(byName.filter { it.rarity == r }, byRarity.filter { it.rarity == r })
        }
        val twins = listOf(augs[0].copy(id = "x1", name = "같은"), augs[1].copy(id = "x2", name = "같은"))
        assertEquals(listOf("x1", "x2"), CustomDraft.sortAugments(twins, SortKey.Name, AppLocale.ko).map { it.id })
        assertEquals(augs, CustomDraft.sortAugments(augs, SortKey.Default, AppLocale.ko))
    }
}
