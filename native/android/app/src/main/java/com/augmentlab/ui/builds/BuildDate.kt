package com.augmentlab.ui.builds

import com.augmentlab.core.data.AppLocale
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** 빌드 카드 날짜 (RN `builds/utils/date.ts`) — 오늘·어제는 말로, 그 밖은 "11.18"(다른 해면 "2025.11.18"). 로컬 자정 기준. */
object BuildDate {
    /** `createdAt`(ISO, `Z`·오프셋 둘 다) → 기기 시간대 날짜. 못 읽으면 null. */
    private fun localDate(iso: String, now: ZonedDateTime): LocalDate? =
        runCatching { OffsetDateTime.parse(iso).atZoneSameInstant(now.zone).toLocalDate() }.getOrNull()

    /** 못 읽는 날짜는 빈 문자열(RN은 "NaN.NaN"). */
    fun dayLabel(iso: String, locale: AppLocale, now: ZonedDateTime = ZonedDateTime.now()): String {
        val date = localDate(iso, now) ?: return ""
        val today = now.toLocalDate()
        return when (ChronoUnit.DAYS.between(date, today)) {
            0L -> if (locale == AppLocale.ko) "오늘" else "Today"
            1L -> if (locale == AppLocale.ko) "어제" else "Yesterday"
            else -> {
                val md = "${date.monthValue}.${date.dayOfMonth}"
                if (date.year == today.year) md else "${date.year}.$md"
            }
        }
    }

    /** 최근 7일(오늘 포함) 안에 만든 빌드인지 — 홈 필터 "최근 7일". 미래 날짜도 참(RN과 같다). */
    fun isWithinWeek(iso: String, now: ZonedDateTime = ZonedDateTime.now()): Boolean {
        val date = localDate(iso, now) ?: return false
        return ChronoUnit.DAYS.between(date, now.toLocalDate()) < 7
    }
}
