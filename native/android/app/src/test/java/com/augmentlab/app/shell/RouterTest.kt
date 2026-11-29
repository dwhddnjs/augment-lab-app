package com.augmentlab.app.shell

import com.augmentlab.core.data.GameDataStore
import com.augmentlab.core.data.RepoData
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.core.storage.BuildStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterTest {
    private val settings = AppSettings(MemoryKeyValueStore(), listOf("ko"))
    private val router = Router(settings, GameDataStore(settings.locale, RepoData::gameData), BuildStore(MemoryKeyValueStore()))

    @Test fun backClosesTopmostFirst() {
        router.push(StackRoute.Builds)
        router.presentTierlistChampion("266")
        router.showModeSelect()
        assertEquals("/mode-select", router.screenName)
        assertTrue(router.back())
        assertEquals("/tierlist-champion-modal", router.screenName)
        assertTrue(router.back())
        assertEquals("/(tabs)/(home)/builds", router.screenName)
        assertTrue(router.back())
        assertEquals("/(tabs)/(home)", router.screenName)
        assertFalse(router.back())
        assertFalse("홈 루트에서는 앱 종료(시스템 기본)", router.handlesSystemBack)
    }

    @Test fun systemBackGoesHomeFromOtherTabRoot() {
        router.selectTab(AppTab.MyPage)
        assertTrue(router.handlesSystemBack)
        router.systemBack()
        assertEquals(AppTab.Home, router.tab)
    }

    @Test fun stacksArePerTab() {
        router.push(StackRoute.Builds)
        router.selectTab(AppTab.MyPage)
        router.push(StackRoute.Data)
        router.selectTab(AppTab.Home)
        assertEquals(listOf(StackRoute.Builds), router.entries(AppTab.Home).map { it.route })
        assertEquals(listOf(StackRoute.Data), router.entries(AppTab.MyPage).map { it.route })
    }

    @Test fun buildDetailHidesTabBar() {
        router.push(StackRoute.Build("abc"))
        assertTrue(router.hidesTabBar)
        assertEquals("/build/[id]", router.screenName)
    }

    @Test fun deepLinks() {
        router.open(Route.Push(StackRoute.Data))
        assertEquals(AppTab.MyPage, router.tab)
        assertEquals(listOf(StackRoute.Data), router.entries(AppTab.MyPage).map { it.route })

        router.open(Route.ShowSheet(Sheet.TierlistChampion("266")))
        assertEquals("콜드 스타트로 열고 닫으면 티어리스트가 보인다", AppTab.Tierlist, router.tab)
        router.back()
        assertNull(router.sheet)
        assertEquals("/(tabs)/(tierlist)", router.screenName)
    }

    @Test fun championSelectReplacesModeSelect() {
        router.showModeSelect()
        router.presentChampionSelect(LaunchMode.Custom)
        assertFalse(router.modeSelectShown)
        assertEquals(Sheet.ChampionSelect(LaunchMode.Custom), router.sheet)
    }
}
