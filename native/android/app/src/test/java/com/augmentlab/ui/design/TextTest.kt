package com.augmentlab.ui.design

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class TextTest {
    private fun AnnotatedString.weights() = spanStyles.mapNotNull { s -> s.item.fontWeight?.let { Triple(s.start, s.end, it.weight) } }
    private fun AnnotatedString.sizes() = spanStyles.mapNotNull { s -> s.item.fontSize.takeIf { it != TextUnit.Unspecified }?.let { Triple(s.start, s.end, it) } }
    private fun AnnotatedString.scaleX() = spanStyles.mapNotNull { s -> s.item.textGeometricTransform?.let { Triple(s.start, s.end, it.scaleX) } }

    @Test fun hangulRunsGetSmallerAndLighter() {
        // "승률 58%": 한글 0..2만 0.95em·600 → 500, 공백·숫자는 굵기 그대로 가로만 늘린다
        val s = AnnotatedString("승률 58%").iosGlyphs(FontWeight.SemiBold, 13.sp)
        assertEquals(listOf(Triple(0, 2, 500)), s.weights())
        assertEquals(listOf(Triple(0, 2, 0.95f.em)), s.sizes())
        // 공백은 굵기별 늘림, 숫자·%는 SF 숫자 폭만큼 더 늘린다
        assertEquals(listOf(Triple(2, 3, 1.08f), Triple(3, 6, 1.08f * 1.065f)), s.scaleX())
    }

    @Test fun spanWeightWins() {
        val s = buildAnnotatedString { append("가 "); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("나") } }
        // 원래 span(2..3 700) + 한글 보정 0..1 400 → 300, 2..3 700 → 630
        assertEquals(listOf(Triple(2, 3, 700), Triple(0, 1, 300), Triple(2, 3, 630)), s.iosGlyphs(FontWeight.Normal, 16.sp).weights())
    }

    @Test fun latinOnlyIsStretchedByWeightAndSize() {
        assertEquals(listOf(Triple(0, 10, 1.11f)), AnnotatedString("Riot Games").iosGlyphs(FontWeight.Bold, 14.sp).scaleX())
        // 28pt 이상(큰 제목)은 SF Display라 덜 늘린다
        assertEquals(listOf(Triple(0, 10, 1.035f)), AnnotatedString("Riot Games").iosGlyphs(FontWeight.Bold, 34.sp).scaleX())
        assertEquals(emptyList<Any>(), AnnotatedString("Riot Games").iosGlyphs(FontWeight.Bold, 14.sp).weights())
    }

    @Test fun noWeightMeansSizeOnly() {
        val s = AnnotatedString("가나").iosGlyphs(null, 16.sp)
        assertEquals(emptyList<Any>(), s.weights())
        assertEquals(listOf(Triple(0, 2, 0.95f.em)), s.sizes())
    }
}
