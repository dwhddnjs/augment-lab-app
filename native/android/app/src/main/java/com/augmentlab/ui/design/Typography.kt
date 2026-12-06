package com.augmentlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 타이포 토큰 (`Typography`). 시스템 폰트(Roboto), 커스텀 폰트 없음. RN 숫자 weight는 `FontWeight(600)`처럼 그대로 쓴다. */
enum class TypeStyle(val size: Float, val lineHeight: Float, val weight: FontWeight) {
    Display(48f, 52f, FontWeight.Bold),
    Title(32f, 40f, FontWeight.Bold),
    Heading(20f, 28f, FontWeight.SemiBold),
    Body(16f, 24f, FontWeight.Medium),
    Label(14f, 20f, FontWeight.SemiBold),
    Caption(12f, 16f, FontWeight.Medium),
}

/** RN처럼 줄마다 고정 높이, 글자는 줄 가운데, 첫·끝 줄도 자르지 않는다. */
private val RnLineHeight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/**
 * iOS 기본 텍스트처럼 한글을 **어절(띄어쓰기) 단위**로 줄바꿈한다 — Android 기본은 음절 단위라 "스킬\n을"처럼 낱말이 갈렸다.
 * 전략은 iOS와 같은 탐욕(Simple). Phrase는 Android 13+에서만 먹는다(그 아래는 음절 단위 그대로).
 * 카드 설명처럼 iOS도 음절 단위인 곳은 호출측이 `LineBreak.Simple`로 덮는다.
 */
private val HangulWordBreak = LineBreak(LineBreak.Strategy.Simple, LineBreak.Strictness.Normal, LineBreak.WordBreak.Phrase)
/** Phrase는 글자 로케일이 한국어일 때만 먹는다 — 기기 언어가 영어여도(앱 언어만 한국어) 어절로 끊게 늘 한국어로 둔다. 영문 줄바꿈은 같다. */
private val HangulLocale = LocaleList("ko")
/** SF는 숫자가 비례폭("1"이 좁다), Roboto는 기본 고정폭 — 같은 폭으로 보이게 비례폭. 고정폭이 필요한 곳(부팅 %)은 "tnum"으로 덮는다 */
private const val ProportionalDigits = "pnum"

/**
 * RN 텍스트 재현 (`ThemedText type=` 대응). 글자 크기 설정은 RN처럼 크기·줄높이를 함께 키운다(sp).
 * - `scales = false`: 글자 크기 설정 무시(카드·스티커 텍스트, RN `allowFontScaling={false}`).
 * - 상속 주의: RN `ThemedText`는 덮어쓰지 않은 속성을 body 16/24/500에서 물려받는다(spec §1.2).
 *   크기만 바꿀 땐 weight를 그대로 둔다. [ProvidePalette]가 body를 `LocalTextStyle` 기본으로 깐다.
 */
@Composable @ReadOnlyComposable
fun rnText(style: TypeStyle = TypeStyle.Body, scales: Boolean = true): TextStyle =
    rnText(style.size, style.lineHeight, style.weight, scales)

/** 토큰 밖 크기(11/14/600 등) */
@Composable @ReadOnlyComposable
fun rnText(size: Float, lineHeight: Float, weight: FontWeight = FontWeight.Medium, scales: Boolean = true): TextStyle {
    // 고정 크기는 dp→sp로 바꾼다. Android 14 비선형 글자 배율도 이 변환이 되돌린다.
    val d = LocalDensity.current
    fun sp(v: Float) = if (scales) v.sp else with(d) { v.dp.toSp() }
    return TextStyle(fontSize = sp(size), lineHeight = sp(lineHeight), fontWeight = weight, lineHeightStyle = RnLineHeight, lineBreak = HangulWordBreak, localeList = HangulLocale, fontFeatureSettings = ProportionalDigits)
}

/** `ThemedView surface=` 대응: `Modifier.surfaceBackground { raised }` */
@Composable
fun Modifier.surfaceBackground(pick: Palette.Surface.() -> Color = { base }): Modifier =
    background(LocalPalette.current.surface.pick())
