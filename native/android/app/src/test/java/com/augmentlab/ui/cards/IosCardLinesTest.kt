package com.augmentlab.ui.cards

import org.junit.Assert.assertEquals
import org.junit.Test

class IosCardLinesTest {
    private val amount = Regex("""\d[\d,]*\s*(?:골드|gold|원)""", RegexOption.IGNORE_CASE)

    /** 정답지: macOS CoreText(CTFramesetter, SF)가 영어 카드 설명 전체를 크기·폭마다 끊은 자리 — scripts/sf-card-metrics.sh */
    @Test fun matchesCoreTextBreaksForAllEnglishCards() {
        val rows = javaClass.getResource("/ios-card-breaks.tsv")!!.readText().lines().filter { it.isNotBlank() }
        val wrong = rows.mapNotNull { row ->
            val (size, width, expected, raw) = row.split('\t')
            val text = raw.replace("\\n", "\n")
            val bold = amount.findAll(text).map { it.range }.toList()
            val got = iosCardBreaks(text, { i -> bold.any { i in it } }, size.toFloat(), width.toFloat())?.joinToString(",")
            if (got == expected) null else "$size/$width [$expected] ≠ [$got] $text"
        }
        assertEquals("${wrong.size}/${rows.size} 틀림\n" + wrong.take(8).joinToString("\n"), 0, wrong.size)
    }
}
