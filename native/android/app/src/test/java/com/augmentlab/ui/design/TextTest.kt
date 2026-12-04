package com.augmentlab.ui.design

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class TextTest {
    private fun AnnotatedString.weights() = spanStyles.map { Triple(it.start, it.end, it.item.fontWeight?.weight) }

    @Test fun onlyHangulRunsGetLighter() {
        // "승률 58%": 한글 0..2만 600 → 500, 공백·숫자는 그대로
        assertEquals(listOf(Triple(0, 2, 500)), AnnotatedString("승률 58%").lighterHangul(FontWeight.SemiBold).weights())
    }

    @Test fun spanWeightWins() {
        val s = buildAnnotatedString { append("가 "); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("나") } }
        // 원래 span(2..3 700) + 한글 보정 0..1 → 300, 2..3 → 600
        assertEquals(listOf(Triple(2, 3, 700), Triple(0, 1, 300), Triple(2, 3, 600)), s.lighterHangul(FontWeight.Normal).weights())
    }

    @Test fun untouchedWithoutHangulOrWeight() {
        val latin = AnnotatedString("Riot Games")
        assertSame(latin, latin.lighterHangul(FontWeight.Bold))
        assertEquals(emptyList<Any>(), AnnotatedString("가나").lighterHangul(null).weights())
    }
}
