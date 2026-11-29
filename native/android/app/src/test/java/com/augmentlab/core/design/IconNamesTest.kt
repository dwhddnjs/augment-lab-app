package com.augmentlab.core.design

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class IconNamesTest {
    private fun glyphs(name: String): Map<String, Int> =
        Json.decodeFromString(File("src/main/assets/glyphmaps/$name.json").readText())

    @Test fun mappedSfNamesExistInGlyphmaps() {
        val mci = glyphs("MaterialCommunityIcons")
        val mi = glyphs("MaterialIcons")
        // 희귀도 대체 글리프 + 스와치에 쓰는 이름도 함께 본다
        val extra = listOf("shield", "star", "shimmer", "refresh", "snowflake")
        assertEquals(emptyList<String>(), (SfSymbols.mci.values + extra).filterNot(mci::containsKey))
        assertEquals(emptyList<String>(), SfSymbols.mi.values.filterNot(mi::containsKey))
    }
}
