package com.augmentlab.ui.cards

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

// 기대값 = RN `cardWidthFor` 같은 입력. iPhone 17 Pro 가로 창 전체 874×402 → 144(I-41-06 실측), 안전 영역을 뺀 750×381 → 137.
class CardLayoutTest {
    @Test fun heightBound() {
        assertEquals(144.dp, CardLayout.cardWidth(874.dp, 402.dp))
        assertEquals(137.dp, CardLayout.cardWidth(750.dp, 381.dp))
    }

    @Test fun widthBound() {
        assertEquals(101.dp, CardLayout.cardWidth(400.dp, 800.dp)) // floor((400-48-48)/3)
        assertEquals(129.dp, CardLayout.cardWidth(600.dp, 402.dp, gap = 12.dp, count = 4)) // 마에스트로 4장
    }

    @Test fun heightRounds() {
        assertEquals(224.dp, CardLayout.height(144.dp)) // round(224.0)
        assertEquals(171.dp, CardLayout.height(110.dp)) // round(171.11)
    }
}
