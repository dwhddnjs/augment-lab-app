package com.augmentlab.app.shell

import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.core.storage.BuildHeadliner
import java.net.URLEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// 딥링크 파싱 (app-shell §2). iOS `Route.selfCheck()`와 같은 항목.
class RouteTest {
    private fun parse(s: String) = Route.parse(s)

    @Test fun paths() {
        assertEquals(Route.Push(StackRoute.Build("abc")), parse("augmentlab://build/abc"))
        assertEquals(Route.Push(StackRoute.Build("abc", saved = true)), parse("augmentlab:///build/abc?saved=1"))
        assertEquals(Route.Push(StackRoute.Builds), parse("augmentlab://(tabs)/(home)/builds"))
        assertEquals(Route.Push(StackRoute.Data), parse("AugmentLab://data"))
        assertEquals(Route.Tab(AppTab.Home), parse("augmentlab://"))
        assertEquals(Route.ModeSelect, parse("com.augmentlab://mode-select"))
        assertNull(parse("augmentlab://nope"))
        assertNull(parse("https://build/abc"))
        assertNull(parse("augmentlab://build"))
        assertNull(parse("augmentlab://tierlist-champion-modal"))
        assertEquals(Route.ShowSheet(Sheet.TierlistChampion("266")), parse("augmentlab://tierlist-champion-modal?key=266"))
    }

    @Test fun championSelectFallbacks() {
        assertEquals(Route.ShowSheet(Sheet.ChampionSelect(LaunchMode.Custom, null)), parse("augmentlab://select-champion-modal?mode=custom&headliner=nope"))
        assertEquals(Route.ShowSheet(Sheet.ChampionSelect(LaunchMode.Aram, HeadlinerId.Kda)), parse("augmentlab://select-champion-modal?mode=??&headliner=kda"))
    }

    @Test fun drafts() {
        assertEquals(Route.StartDraft(Draft.Aram(AramParams("Ahri", headliner = HeadlinerId.TrueDamage))), parse("augmentlab://aram?championId=Ahri&mode=arena&headliner=true-damage"))
        assertEquals(Route.StartDraft(Draft.Custom("")), parse("augmentlab://custom"))
    }

    @Test fun itemsFallbacks() {
        val broken = parse("augmentlab://aram-items?picked=%5Bbroken&headliner=%7B%7D&championId=Ahri") as Route.Items
        assertEquals(ItemSelectParams(emptyList(), null, "Ahri"), broken.params)

        val headliner = URLEncoder.encode("""{"id":"pentakill","skills":["q"],"stickers":[]}""", Charsets.UTF_8)
        val picked = URLEncoder.encode("""[{"id":"a1","name":"A","description":"d","rarity":"gold","iconPath":"p","transmuted":true}]""", Charsets.UTF_8)
        val ok = parse("augmentlab://aram-items?headliner=$headliner&picked=$picked") as Route.Items
        assertEquals(BuildHeadliner("pentakill", listOf(SkillKey.Q)), ok.params.headliner)
        assertEquals(listOf("a1" to true), ok.params.picked.map { it.id to it.transmuted })

        // 인코딩 안 된 JSON도 받는다(java.net.URI라면 거부)
        val raw = parse("""augmentlab://aram-items?headliner={"id":"kda"}""") as Route.Items
        assertEquals(BuildHeadliner("kda"), raw.params.headliner)
    }
}
