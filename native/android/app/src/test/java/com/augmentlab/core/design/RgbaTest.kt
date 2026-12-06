package com.augmentlab.core.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RgbaTest {
    @Test fun parsesTokenForms() {
        assertEquals(Rgba(14 / 255f, 15 / 255f, 18 / 255f), Rgba.parse("#0E0F12"))
        assertEquals(Rgba(0xE8 / 255f, 0x38 / 255f, 0x50 / 255f, 0x4D / 255f), Rgba.parse("#E83850" + "4D")) // RN `color + StageAlpha.glow`
        assertEquals(Rgba(0f, 233 / 255f, 148 / 255f, 0.14f), Rgba.parse("rgba(0,233,148,0.14)"))
        assertEquals(Rgba(8 / 255f, 9 / 255f, 11 / 255f, 0.96f), Rgba.parse("rgba(8, 9, 11, 0.96)"))
    }

    @Test fun rejectsTypos() {
        for (bad in listOf("#0E0F1", "0E0F12", "#GGGGGG", "rgba(1,2,3)", "rgb(1,2,3)", "", "#+0E0F12F")) assertNull(bad, Rgba.parse(bad))
    }
}
