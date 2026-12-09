package com.augmentlab.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// 기대값은 RN `src/lib/ddragon.ts`를 `npx tsx`로 실행해 뽑은 골든 값이다(2026-11-30, ddragonVersion 고정).
class CdnTest {
    private val cdn = Cdn("16.16.1")
    private val adapt = "/lol-game-data/assets/ASSETS/UX/Cherry/Augments/Icons/ADAPt_small.png"
    private val bees = "/lol-game-data/assets/ASSETS/UX/Cherry/Augments/Icons/Bees_small.png"
    private val mixed = "/LOL-Game-Data/Assets/ASSETS/Items/Icons2D/Foo_Small.PNG"
    private val cd = "https://raw.communitydragon.org/latest"

    @Test fun ddragon() {
        assertEquals("https://ddragon.leagueoflegends.com/cdn/16.16.1/img/champion/Aatrox.png", cdn.championSquareUrl("Aatrox.png"))
        assertEquals("https://ddragon.leagueoflegends.com/cdn/16.16.1/img/item/3031.png", cdn.itemImageUrl("3031.png"))
        assertEquals("https://ddragon.leagueoflegends.com/cdn/16.16.1/img/spell/ApheliosW.png", cdn.spellImageUrl("ApheliosW.png"))
        assertEquals("https://ddragon.leagueoflegends.com/cdn/img/champion/splash/Aatrox_0.jpg", Cdn.championSplashUrl("Aatrox"))
        assertEquals("https://ddragon.leagueoflegends.com/cdn/img/champion/centered/Aatrox_0.jpg", Cdn.championCenteredUrl("Aatrox"))
    }

    @Test fun cdragonIcon() {
        assertEquals("$cd/plugins/rcp-be-lol-game-data/global/default/assets/ux/cherry/augments/icons/adapt_small.png", Cdn.cdragonIconUrl(adapt))
        assertEquals("$cd/plugins/rcp-be-lol-game-data/global/default/assets/items/icons2d/foo_small.png", Cdn.cdragonIconUrl(mixed))
    }

    @Test fun augmentChain() {
        assertEquals(
            listOf(
                "$cd/game/assets/ux/cherry/augments/icons/adapt_large.png",
                "$cd/game/assets/ux/cherry/augments/icons/adapt.png",
                "$cd/plugins/rcp-be-lol-game-data/global/default/assets/ux/cherry/augments/icons/adapt_small.png",
            ),
            Cdn.augmentImageUrls(adapt),
        )
        assertEquals(
            listOf(
                "$cd/game/assets/items/icons2d/foo_large.png",
                "$cd/game/assets/items/icons2d/foo.png",
                "$cd/plugins/rcp-be-lol-game-data/global/default/assets/items/icons2d/foo_small.png",
            ),
            Cdn.augmentImageUrls(mixed),
        )
        assertEquals(emptyList<String>(), Cdn.augmentImageUrls(bees))
    }

    @Test fun localIcons() {
        assertEquals("augments_bees", Cdn.localAugmentIcon(bees))
        assertNull(Cdn.localAugmentIcon(adapt))
        assertEquals(10, Cdn.LOCAL_AUGMENT_NAMES.size)
        // drawable 파일이 실제로 있는지(A-00 에셋 복사와 이름 규칙이 맞는지)
        val res = java.io.File("src/main/res/drawable-nodpi")
        Cdn.LOCAL_AUGMENT_NAMES.forEach { org.junit.Assert.assertTrue("augments_$it.png 없음", res.resolve("augments_$it.png").isFile) }
    }

    @Test fun classIcon() {
        assertEquals("$cd/plugins/rcp-fe-lol-static-assets/global/default/npe-ft-role-icon-marksman.png", Cdn.championClassIconUrl("Marksman"))
        assertNull(Cdn.championClassIconUrl("Foo"))
    }

    @Test fun dataIconUrlGoesFirst() {
        val path = "/lol-game-data/assets/ASSETS/UX/Cherry/Augments/Icons/E2eOnlyNew_small.png"
        val before = Cdn.augmentImageUrls(path)
        Cdn.registerAugmentIcons(listOf(Augment("x", "x", "", Rarity.values().first(), path, iconUrl = "/data/v1/img/e2eonlynew.png")))
        assertEquals(listOf("https://augmentlab.pages.dev/data/v1/img/e2eonlynew.png") + before, Cdn.augmentImageUrls(path))
    }
}
