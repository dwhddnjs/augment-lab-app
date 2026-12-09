package com.augmentlab.infra.account

import com.augmentlab.app.shell.AppTab
import com.augmentlab.app.shell.Route
import com.augmentlab.app.shell.Router
import com.augmentlab.core.data.GameDataStore
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.core.data.RepoData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// 로그인 딥링크 `augmentlab://auth?ticket=…|error=…` (spec/auth.md §3) — RouteTest는 A-70 소유 밖이라 여기
class AuthRouteTest {
    @Test fun `ticket·error를 풀고, 둘 다 없으면 모르는 경로`() {
        assertEquals(Route.Auth(AuthCallback("abc-_1", null)), Route.parse("augmentlab://auth?ticket=abc-_1"))
        assertEquals(Route.Auth(AuthCallback(null, "email_unverified")), Route.parse("augmentlab://auth?error=email_unverified"))
        assertNull(Route.parse("augmentlab://auth"))
        assertNull(Route.parse("augmentlab://auth?ticket="))
        assertNull(Route.parse("augmentlab://auth/x?ticket=a"))
    }

    @Test fun `Router는 마이페이지 탭으로 가서 콜백으로 넘긴다`() {
        val settings = AppSettings(MemoryKeyValueStore())
        val router = Router(settings, GameDataStore(settings.locale, RepoData::gameData), BuildStore(MemoryKeyValueStore()))
        val got = mutableListOf<AuthCallback>()
        router.onAuthCallback = { got += it }
        router.open(Route.parse("augmentlab://auth?ticket=t1")!!)
        assertEquals(AppTab.MyPage, router.tab)
        assertEquals(listOf(AuthCallback("t1", null)), got)
    }
}
