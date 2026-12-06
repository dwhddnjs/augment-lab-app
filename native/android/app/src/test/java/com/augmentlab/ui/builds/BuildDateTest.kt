package com.augmentlab.ui.builds

import com.augmentlab.core.data.AppLocale
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// 기대값 = RN `dayLabel`·`isWithinWeek`를 TZ=Asia/Seoul, now = 2026-12-01 10:00 KST로 돌린 결과(npx tsx).
class BuildDateTest {
    private val now = ZonedDateTime.of(2026, 12, 1, 10, 0, 0, 0, ZoneId.of("Asia/Seoul"))

    @Test fun dayLabel() {
        val cases = listOf(
            "2026-12-01T00:30:00.000Z" to ("오늘" to "Today"),
            "2026-11-30T15:00:00.000Z" to ("오늘" to "Today"), // KST 자정
            "2026-11-30T14:59:00.000Z" to ("어제" to "Yesterday"),
            "2026-11-29T15:00:00.000Z" to ("어제" to "Yesterday"),
            "2026-11-18T03:00:00.000Z" to ("11.18" to "11.18"),
            "2025-11-18T03:00:00.000Z" to ("2025.11.18" to "2025.11.18"),
            "2026-12-02T03:00:00.000Z" to ("12.2" to "12.2"), // 미래
        )
        for ((iso, want) in cases) {
            assertEquals(iso, want.first, BuildDate.dayLabel(iso, AppLocale.ko, now))
            assertEquals(iso, want.second, BuildDate.dayLabel(iso, AppLocale.en, now))
        }
        assertEquals("", BuildDate.dayLabel("nope", AppLocale.ko, now))
    }

    @Test fun isWithinWeek() {
        assertTrue(BuildDate.isWithinWeek("2026-11-24T15:00:00.000Z", now)) // 11/25 KST, 6일 전
        assertFalse(BuildDate.isWithinWeek("2026-11-24T14:59:00.000Z", now)) // 11/24 KST, 7일 전
    }
}
