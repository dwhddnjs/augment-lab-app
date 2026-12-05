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
        // 공백은 굵기별 늘림, 숫자는 한 글자씩 잉크 0.99배, "%"는 1.2배
        assertEquals(listOf(Triple(2, 3, 1.08f), Triple(3, 4, 1.08f * 0.99f), Triple(4, 5, 1.08f * 0.99f), Triple(5, 6, 1.08f * 1.2f)), s.scaleX())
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

    @Test fun cardTextTracksLettersButNotSpaces() {
        // 카드(UILabel) 7.5pt: 한글 (3 × 0.0058 + 0.009) ÷ 0.95, 한글 사이가 아닌 띄어쓰기 (15 − 7.5) × 0.0083,
        // 영문 (10.42 − 7.5) × 0.0102 + (9 − 7.5) × 0.016, 숫자 "1"은 거기에 0.02 − 0.0378(SF·Roboto 자리 차)
        val card = AnnotatedString("가 A1").iosGlyphs(FontWeight.Medium, 7.5.sp, label = true)
        val latin = 2.92f * 0.0102f + 1.5f * 0.016f
        assertEquals(
            listOf(Triple(0, 1, ((3f * 0.0058f + 0.009f) / 0.95f).round()), Triple(1, 2, (7.5f * 0.0083f).round()), Triple(2, 3, latin.round()), Triple(3, 4, (latin + 0.02f - 0.0378f).round())),
            card.tracking(),
        )
        // 일반(SwiftUI) 글자: 한글은 12pt 아래로 더 넓히지 않고, 영문은 자간 없음. 한글 사이가 아닌 작은 중간 굵기 띄어쓰기는 0.03em
        val ui = AnnotatedString("가 A").iosGlyphs(FontWeight.Medium, 7.5.sp)
        assertEquals(listOf(Triple(0, 1, (3f * 0.0058f / 0.95f).round()), Triple(1, 2, 0.03f)), ui.tracking())
    }
    private fun AnnotatedString.tracking() =
        spanStyles.mapNotNull { r -> r.item.letterSpacing.takeIf { it != TextUnit.Unspecified }?.let { Triple(r.start, r.end, it.value.round()) } }
    private fun Float.round() = Math.round(this * 1e5f) / 1e5f

    @Test fun breakOpportunityBetweenDigitsAndHangul() {
        // 숫자·영문↔한글 사이에만 ZWSP, 띄어쓰기 옆·한글끼리는 그대로. 원래 span은 새 위치로 밀린다
        val src = buildAnnotatedString { append("다. "); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("4라운드") }; append(" K/DA") }
        val out = src.iosBreaks()
        assertEquals("다. 4\u200B라운드 K/DA", out.text)
        assertEquals(listOf(Triple(3, 4, 700), Triple(5, 8, 700)), out.weights()) // 폭 없는 ZWSP만 빠진다
        assertEquals("가나 12", AnnotatedString("가나 12").iosBreaks().text)
    }

    @Test fun finalBNidaStaysTogetherOutsideCards() {
        // 받침 ㅂ + "니다"(입니다·집니다)는 ZWJ로 묶는다. "합니다"의 앞("획득")과는 그대로, 카드(UILabel)는 묶지 않는다
        assertEquals("앱입\u200D니\u200D다. 획득합\u200D니\u200D다", AnnotatedString("앱입니다. 획득합니다").iosBreaks().text)
        assertEquals("가니다 입니다", AnnotatedString("가니다 입니다").iosBreaks(label = true).text)
        assertEquals("가니다", AnnotatedString("가니다").iosBreaks().text)
    }

    @Test fun smallUiHangulGapIsTightened() {
        // 13pt 보통 굵기 한글 사이 띄어쓰기(2..3)는 −(15 − 13) × 0.015em, 15pt부터는 보통 영문 자간((14.5 − 15) × 0.0076), 세미볼드는 그대로
        assertEquals(Triple(2, 3, -0.03f), AnnotatedString("가나 다").iosGlyphs(FontWeight.Normal, 13.sp).tracking().single { it.first == 2 })
        assertEquals(listOf(Triple(2, 3, -0.0038f)), AnnotatedString("가나 다").iosGlyphs(FontWeight.Normal, 15.sp).tracking())
        assertEquals(emptyList<Any>(), AnnotatedString("가나 다").iosGlyphs(FontWeight.SemiBold, 13.sp).tracking().filter { it.first == 2 })
    }

    @Test fun tenToElevenPointHangulIsNotTracked() {
        // 10·11pt 세미볼드 미만 한글은 자간 없음, 9·12pt는 (15 − 12) × 0.0058 ÷ 0.95
        assertEquals(emptyList<Any>(), AnnotatedString("가나").iosGlyphs(FontWeight.Medium, 11.sp).tracking())
        val t12 = (3f * 0.0058f / 0.95f).round()
        assertEquals(listOf(Triple(0, 2, t12)), AnnotatedString("가나").iosGlyphs(FontWeight.Medium, 12.sp).tracking())
        assertEquals(listOf(Triple(0, 2, t12)), AnnotatedString("가나").iosGlyphs(FontWeight.Medium, 9.sp).tracking())
    }

    @Test fun deepKernPairGetsItsOwnSpacingOnCards() {
        // 카드 "Your"의 Y만 따로 −0.0863 더 좁힌다, 카드 밖은 그대로
        val t = AnnotatedString("Your").iosGlyphs(FontWeight.Medium, 9.sp, label = true).tracking()
        assertEquals(listOf(0 to 1, 1 to 4), t.map { it.first to it.second })
        assertEquals(-0.0863f, (t[0].third - t[1].third).round(), 1e-4f)
        assertEquals(emptyList<Any>(), AnnotatedString("Your").iosGlyphs(FontWeight.Medium, 9.sp).spanStyles.filter { it.start == 0 && it.end == 1 })
    }

    @Test fun noWeightMeansSizeOnly() {
        val s = AnnotatedString("가나").iosGlyphs(null, 16.sp)
        assertEquals(emptyList<Any>(), s.weights())
        assertEquals(listOf(Triple(0, 2, 0.95f.em)), s.sizes())
    }
}
