package com.augmentlab.ui.design

import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.takeOrElse
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.isSpecified
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.material3.Text as M3Text

/**
 * 앱 전체 `Text` — Material `Text`에 iOS 줄 상자만 씌운다(2026-12-05).
 *
 * Compose는 lineHeight가 글꼴 높이보다 작으면 첫 줄 위·끝 줄 아래에 여백을 더해 글리프가 잘리지 않게 한다.
 * 한글은 Noto CJK(높이 = 크기 × 1.45)로 그려져 17/22 한 줄이 24.6, 32/40 큰 제목이 46.3이 된다.
 * iOS `rnText`는 SF 기준(크기 × 1.19)이라 같은 줄이 22·40 — 화면마다 Android 글자·간격이 2~6dp씩 밀려 내려갔다.
 * 그래서 보고하는 높이만 iOS 줄 상자(줄 수 × lineHeight, 한 줄은 SF 높이보다 작아지지 않음)로 줄이고 글자는 가운데 그대로 둔다.
 * 높이가 고정된 Text·lineHeight 없는 Text는 높이를 건드리지 않는다.
 *
 * 한글이 든 줄은 줄 상자가 Noto CJK 기준으로 잡혀 글리프가 iOS보다 아래에 앉는다(같은 상자에서 잰 차이:
 * 홈 섹션 제목 20 → 1.6, 티어 이름 14 → 1.45, 세그먼트 13 → 0.35, 설정 행 17 → 0.8). 크기 × [HANGUL_LIFT]만큼 올려 그린다.
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    // iOS 기본 줄바꿈(pushOut): 한글 글에서 끝 줄에 어절 하나만 남으면 앞 줄 마지막 어절을 같이 내린다 — 한 번 재 보고 고쳐 다시 그린다.
    // 영어는 내리지 않는다(데이터 관리 "…overwrite current / data", 3x 캡처)
    // ponytail: 고친 글(shown)은 원문이 바뀔 때만 되돌린다 — 같은 글이 폭만 넓어지면(회전) 고친 채로 남는다. 문제 되면 폭을 키로 넣는다
    var shown by remember(text) { mutableStateOf(text) }
    M3Text(
        AnnotatedString(shown).iosBreaks(LocalUiLabelText.current).iosGlyphs(fontWeight ?: style.fontWeight, fontSize.takeOrElse { style.fontSize }, LocalUiLabelText.current),
        // 고쳐 그린 글(줄바꿈·말줄임)이어도 화면 낭독기는 원문을 읽는다
        (if (shown === text) modifier else modifier.clearAndSetSemantics { this.text = AnnotatedString(text) })
            .iosLineBox(style.merge(fontSize = fontSize, lineHeight = lineHeight), text.hasHangul(), LocalUiLabelText.current), color,
        fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight, fontFamily = fontFamily, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow, softWrap = softWrap,
        maxLines = maxLines, minLines = minLines, style = style,
        onTextLayout = { r ->
            if (shown === text) (r.pushOutOrphan() ?: r.trimEllipsisSpace())?.let { shown = it }
            onTextLayout?.invoke(r)
        },
    )
}

/**
 * 끝 줄이 낱말 하나면 앞 줄의 마지막 띄어쓰기를 줄바꿈으로 바꾼 글. 고칠 게 없으면 null.
 * ponytail: 글 전체의 끝 줄만 본다(문단마다는 아니다) — 줄바꿈 문자가 든 긴 글에서 어긋나면 문단별로 늘린다.
 */
private fun TextLayoutResult.pushOutOrphan(): String? {
    val text = layoutInput.text.text
    if (lineCount < 2 || hasVisualOverflow || !text.hasHangul()) return null
    val last = text.substring(getLineStart(lineCount - 1), getLineEnd(lineCount - 1)).trim()
    if (last.isEmpty() || last.contains(' ')) return null
    val prevStart = getLineStart(lineCount - 2)
    val prev = text.substring(prevStart, getLineEnd(lineCount - 2)).trimEnd()
    if (prev.endsWith('\n')) return null
    val space = prev.lastIndexOf(' ')
    if (space <= 0) return null
    return text.replaceRange(prevStart + space, prevStart + space + 1, "\n")
}

/** iOS 말줄임은 앞 공백을 지운다("트위스티드…") — Android는 "트위스티드 …"로 남긴다 */
private fun TextLayoutResult.trimEllipsisSpace(): String? {
    val last = lineCount - 1
    if (last < 0 || !isLineEllipsized(last)) return null
    val end = getLineEnd(last, visibleEnd = true)
    val text = layoutInput.text.text
    if (end <= 0 || end > text.length || !text[end - 1].isWhitespace()) return null
    return text.substring(0, end).trimEnd() + ELLIPSIS
}
private const val ELLIPSIS = "\u2026"

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) = M3Text(
    text.iosBreaks(LocalUiLabelText.current).iosGlyphs(fontWeight ?: style.fontWeight, fontSize.takeOrElse { style.fontSize }, LocalUiLabelText.current),
    modifier.iosLineBox(style.merge(fontSize = fontSize, lineHeight = lineHeight), text.text.hasHangul(), LocalUiLabelText.current), color,
    fontSize = fontSize, fontWeight = fontWeight, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
    softWrap = softWrap, maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style,
)

/** SF Pro 줄 높이 ÷ 크기 (`UIFont.lineHeight`, 17pt → 20.29) */
private const val SF_LINE_RATIO = 1.1935f
/** 한글 글리프를 올리는 양 ÷ 글자 크기 — [HANGUL_SCALE]로 줄인 뒤 다시 잼(홈 14·16·20·34 글리프 중심 ±0.6) */
private const val HANGUL_LIFT = 0.06f

/**
 * Noto CJK 한글은 같은 굵기에서 iOS Apple SD Gothic Neo보다 획이 두껍다. 한글 구간만 그 자리 굵기(span 굵기 > Text 굵기)를
 * 이 표대로 가볍게 그린다 — 시스템 Noto CJK는 가변 글꼴이라 중간 굵기도 먹는다. 섞인 영문·숫자(Roboto)는 그대로.
 * 값은 [HANGUL_SCALE]로 줄인 뒤 같은 글자열 잉크량을 iOS 3x 캡처와 맞춘 것(홈·빌드 목록, 2026-12-05). 굵기를 정하지 않은 구간은 건드리지 않는다.
 */
private fun hangulWeight(w: Int) = w - when {
    w >= 800 -> 130 // heavy: 700이면 +5~10%
    w >= 700 -> 70 // bold: 600이면 -6%
    w >= 600 -> 100
    w >= 500 -> 50 // medium: 400이면 -10%, 500이면 +13%
    else -> 100
}
/**
 * 같은 크기에서 Noto CJK 한글 글리프가 Apple SD Gothic Neo보다 3.5~7.5%(평균 5%) 크다 — 폭·높이 모두(홈·빌드 목록·탭바 잉크 상자, 2026-12-05).
 * 한글 구간만 이 비율로 줄여 그린다. 줄 높이·영문은 그대로.
 */
private const val HANGUL_SCALE = 0.95f
/**
 * 영문·숫자·기호(Roboto)는 SF Pro보다 좁고, 굵을수록 더 좁다 — 같은 글자열 폭 iOS ÷ Android(11~20pt, 영어 홈·빌드 상세·마이페이지 20곳,
 * 2026-12-05). 34pt 큰 제목은 SF Display라 3.5%만. 한글 밖 구간을 그만큼 가로로 늘려 그린다 — 말줄임·줄바꿈 자리가 iOS와 같아진다.
 */
private fun latinScaleX(weight: Int, size: TextUnit) = when {
    size.isSp && size.value >= DISPLAY_FROM -> 1.035f
    // SF는 20pt부터 좁은 Display — 세미볼드는 여기서 이미 좁다(아이템 선택 제목 20pt "Item Select" +7.3%, 챔피언 이름 +3.1%)
    size.isSp && size.value >= SEMIBOLD_DISPLAY_FROM && weight in 600 until 700 -> 1.035f
    weight >= 800 -> 1.09f
    weight >= 700 -> 1.11f
    weight >= 600 -> 1.08f
    weight >= 500 -> 1.06f
    else -> 1.03f
}
private const val DISPLAY_FROM = 28f
private const val SEMIBOLD_DISPLAY_FROM = 20f
/**
 * iOS는 작은 글자일수록 자간을 넓힌다(SF 크기별 tracking) — [HANGUL_SCALE]은 15pt 근처 기준이라 15→12pt 사이에서 pt당 0.0058em씩 더 띄운다.
 * SwiftUI 글자는 12pt 아래로 더 넓어지지 않는다(티어리스트 12·14pt, 챔피언 변경 9pt 이름으로 맞춤).
 */
private const val TRACKING_FROM = 15f
private const val TRACKING_FLOOR = 12f
private const val TRACKING_PER_PT = 0.0058f
/**
 * 카드 글자(iOS `CardLabel` = UILabel)는 같은 크기 SwiftUI 글자보다 넓다. 한글은 12pt 아래에서 0.009em 더,
 * 영문·숫자는 10.9pt 아래 pt당 0.0129em(가로 배율이 한 번 더 곱해진다) 더 띄우고 그 위로는 좁힌다 — 띄어쓰기는 빼고(iOS는 한글 사이 공백을 한글 글꼴로 그린다).
 * 커스텀 compact 카드 설명 7.5 "추가 공격력을 주문력으로 전" 83.7 ↔ 83.7, 드래프트 카드 설명 9 일곱 줄 −1.3 → ±0.5,
 * "Convert Bonus Attack" 82.0 ↔ 82.7, 카드 이름 10 굵게 ±1.
 */
private const val LABEL_HANGUL_EXTRA = 0.009f
/**
 * 영어 드래프트 카드(3x) 낱말·띄어쓰기를 따로 쟀다: 설명 9pt는 낱말이 글자당 0.09 넓고 띄어쓰기가 0.45 좁았고,
 * 이름 12pt 굵게는 낱말이 맞고 띄어쓰기만 0.3 좁았다. 글자는 10.42pt에서 0(그 위로 좁힘), 영문 사이 띄어쓰기는 15pt에서 0으로 더 띄운다.
 */
private const val LABEL_LATIN_ZERO = 10.42f
private const val LABEL_LATIN_PER_PT = 0.0102f
/** 9pt 아래는 더 가파르다 — 스킬 카드 8pt 낱말이 위 식으로 3% 좁았다(8pt 0.041em이 맞음) */
private const val LABEL_SMALL_FROM = 9f
private const val LABEL_SMALL_PER_PT = 0.016f
/** 한글 사이 띄어쓰기도 9pt 아래에선 좁았다(스킬 카드 8pt −0.3, 커스텀 카드 7.5pt −0.4 → "저항력 감 / 소") */
private const val LABEL_HANGUL_SPACE_PER_PT = 0.03f
private const val LABEL_SPACE_ZERO = 15f
private const val LABEL_SPACE_PER_PT = 0.0083f
/** 카드 숫자는 9pt부터 글자보다 0.025em 더("%"는 [PERCENT_INK_LABEL]로 따로 — "20%" −0.6, "deal 5-50 bonus magic" −1.4였다. 0.035면 "speed (1.75% per 1"이 +1.6이라 가운데). 8pt 숫자는 이 보정 없이("20," +1.7 → +1.1, "10%," −0.5) */
private const val LABEL_FIGURE_EXTRA = 0.025f
/**
 * SwiftUI 작은 글자(13pt 아래, 500 이상)도 한글 사이가 아닌 띄어쓰기가 좁았다 — 티어리스트 수치 줄 "54.9% · Pick 9.7%"
 * 띄어쓰기마다 −0.3~−0.6(낱말은 ±0.4), 한국어 "%␣·" −0.4·"픽␣9"는 맞음.
 */
private const val UI_SPACE_BELOW = 13f
private const val UI_SPACE_WEIGHT = 500
private const val UI_SPACE_EXTRA = 0.03f
/** 카드 굵은 이름은 12pt 아래로 더 띄운다 — 커스텀 카드 10pt 이름 −2%("Blunt Force" 57.7 ↔ 56.3) */
private const val BOLD = 700
private const val LABEL_BOLD_FROM = 12f
private const val LABEL_BOLD_PER_PT = 0.0065f
/** 세미볼드 이상 한글은 작아도 넓히지 않는다(탭 라벨 10pt "티어리스트" 41.7 ↔ 42.7, 카드 이름 10pt 굵게) */
private const val TRACKING_MAX_WEIGHT = 600
/**
 * SwiftUI 10·11pt(세미볼드 미만) 한글은 12pt 자간을 이어받지 않고 15pt와 같은 폭이다 — 음절마다 +0.2 넓었다
 * (커스텀 "카드를 넣어주세요" 11pt, 챔피언 정보 "데마시아의 힘 · 전사 · 탱커" 10pt, 낱말 시작 사이로 잼). 9pt 챔피언 이름·12pt 설명은 12pt 값이 맞다.
 */
private const val FLAT_FROM = 10f
private fun hangulTracking(size: TextUnit, label: Boolean, weight: Int): TextUnit {
    if (!size.isSp || weight >= TRACKING_MAX_WEIGHT) return TextUnit.Unspecified
    if (!label && size.value >= FLAT_FROM && size.value < TRACKING_FLOOR) return TextUnit.Unspecified
    val ui = (TRACKING_FROM - max(size.value, TRACKING_FLOOR)).coerceAtLeast(0f) * TRACKING_PER_PT
    val t = ui + if (label && size.value < TRACKING_FLOOR) LABEL_HANGUL_EXTRA else 0f
    return if (t > 0f) (t / HANGUL_SCALE).em else TextUnit.Unspecified
}
private fun latinTracking(size: TextUnit, label: Boolean, weight: Int, figure: Boolean = false) = when {
    !size.isSp -> TextUnit.Unspecified
    label -> ((LABEL_LATIN_ZERO - size.value) * LABEL_LATIN_PER_PT + max(0f, LABEL_SMALL_FROM - size.value) * LABEL_SMALL_PER_PT +
        (if (figure && size.value >= LABEL_SMALL_FROM) LABEL_FIGURE_EXTRA else 0f) +
        (if (weight >= BOLD) max(0f, LABEL_BOLD_FROM - size.value) * LABEL_BOLD_PER_PT else 0f)).em
    weight < REGULAR_TRACKED_BELOW -> ((REGULAR_TRACKING_ZERO - size.value) * REGULAR_TRACKING_PER_PT).em
    else -> TextUnit.Unspecified
}
/**
 * SF는 크기마다 자간이 다르다(13pt −0.08 → 17pt −0.43pt). 보통 굵기(400) 영문·숫자만 크기별로 맞춘다 — 목록 행 17pt
 * "Manage Data" +4.1%, 꼬리말 13pt 첫 줄 −2.1%였다. 더 굵은 글자는 [latinScaleX]가 쓰이는 크기에서 이미 맞춘 값이라 두었다.
 */
private const val REGULAR_TRACKED_BELOW = 500
/**
 * 작은 글자(카드 밖)에서 한글 낱말 사이 띄어쓰기는 iOS가 좁다 — 낱말 폭은 같고 띄어쓰기만 13pt 보통 굵기에서 0.5pt, 12pt 중간 굵기에서 0.3pt씩 넓었다
 * (데이터 관리 설명·각주 줄 끝 +5.0, 마이페이지 각주 +4.4, 빌드 상세 헤드라이너 설명 +1.7). 17pt 행 이름은 맞으니 15pt에서 0, 13pt까지 pt당 이만큼
 * 당기고 그 아래는 같게 둔다(띄어쓰기 자간 전체를 이 값으로). 세미볼드 이상은 한글 자간처럼 두었다.
 */
private const val HANGUL_GAP_PER_PT = 0.015f
private const val HANGUL_GAP_FLOOR = 13f
private const val REGULAR_TRACKING_ZERO = 14.5f
private const val REGULAR_TRACKING_PER_PT = 0.0076f

/** 이 안의 [Text]는 iOS `CardLabel`(UILabel)처럼 넓게 그린다 — 카드(증강·드래프트·스킬) 글자만 */
val LocalUiLabelText = staticCompositionLocalOf { false }
/**
 * SF 숫자(비례폭)는 Roboto 비례폭 숫자보다 잉크가 좁고 옆 여백이 넓다("5" 6.0 ↔ 6.7, 글자 자리는 티어리스트 "58.3%" 36.0 ↔ 33.2).
 * 잉크는 줄이고 자리는 자간으로 채운다 — 가로 배율만 키우면 자리는 맞아도 숫자가 뭉툭해진다.
 */
private const val DIGIT_INK = 0.99f
private const val DIGIT_SPACING = 0.02f
/**
 * 숫자마다 SF와 Roboto(pnum) 자리 폭 차이가 다르다 — CoreText 12pt 500에서 잰 차이에서 평균을 뺀 나머지(em). "0"~"9", "."
 * (날짜 "2026. 12. 5." +2.0: "2"·"1"·"."이 상대적으로 넓고 "4"는 좁다)
 */
private val DIGIT_FIT = floatArrayOf(-0.0041f, -0.0378f, -0.0155f, 0.0088f, 0.026f, 0.0013f, 0.0102f, -0.0043f, 0.0049f, 0.0102f)
private const val DOT_FIT = -0.0133f
private fun Char.fit() = if (this == '.') DOT_FIT else DIGIT_FIT.getOrElse(this - '0') { 0f }
/**
 * 기호 중 SF와 자리 폭이 크게 다른 것(CoreText 12pt 500, em) — "/"는 SF가 0.81배로 좁고 "-"는 1.40배로 넓다.
 * 아이템 선택 "0 / 6" +1.4, 영어 카드 "deal 5-50 bonus magic" −1.0이었다. 다른 기호는 CoreText 값과 캡처가 엇갈려 두었다.
 */
/**
 * 카드(UILabel) 영문 중 SF 커닝이 Roboto보다 훨씬 깊은 글자쌍 — CoreText 9pt 500: "Yo" −0.787 ↔ −0.286(카드 설명 첫 "Your" 49곳).
 * 앞 글자에 자간을 따로 주면 그 쌍의 Roboto 커닝은 빠지므로 SF 커닝 ÷ 9 − 전체 쌍 평균 차(−0.0012)를 준다. 영어 Flashy "Your Flash has 1 Ammo"가 Android에서만 0.2 넘쳐 "Ammo"가 내려갔다.
 */
private val PAIR_KERN = mapOf("Yo" to -0.0863f, "Te" to -0.0947f, "Ta" to -0.0978f, "Tr" to -0.0658f, "Wa" to -0.0522f, "We" to -0.0513f, "Wo" to -0.0513f)
private fun Char.punctFit() = when (this) { '/' -> -0.098f; '-' -> 0.116f; else -> 0f }
private fun Char.isFigure() = this in '0'..'9' || this == '.' || this == '%'
/** "%"는 거꾸로 잉크가 좁다(티어리스트 9.3 ↔ 8.5, 커스텀 카드 7.5pt 6.3 ↔ 5.3). SwiftUI 글자는 자리를 당겨 티어리스트 말줄임 위치를 지킨다 */
private const val PERCENT_INK = 1.2f
private const val PERCENT_INK_LABEL = 1.26f
private const val PERCENT_SPACING_UI = -0.07f
/** 카드 "%"도 9pt부터는 잉크만 키우고 자리는 당긴다("40% 아래일 때" +2.0, "70%에" +1.7이었다). 7.5pt는 넓은 자리 그대로("Gain 1% bonus / damage" 줄바꿈) */
private const val PERCENT_SPACING_LABEL = -0.05f
private fun TextUnit.plusEm(x: Float) = if (x == 0f) this else if (isUnspecified) x.em else (value + x).em

/**
 * iOS(UAX#14 + hangulWordPriority)는 한글끼리만 붙이고 숫자·영문과 한글 사이에선 줄을 바꾼다("…획득합니다. 4 / 라운드가").
 * Android Phrase는 어절을 통째로 넘긴다 — 그 사이에 폭 없는 줄바꿈 기회(ZWSP)를 넣는다.
 */
internal fun AnnotatedString.iosBreaks(label: Boolean = false): AnnotatedString {
    fun Char.latin() = this in '0'..'9' || this in 'A'..'Z' || this in 'a'..'z'
    fun Char.finalB() = this in '\uAC00'..'\uD7A3' && (this - '\uAC00') % JONG_COUNT == JONG_B
    // iOS(카드 밖)는 한글을 음절로 끊어도 받침 ㅂ + "니다"는 쪼개지 않는다 — 알림 "지워\n집니다.", 각주 "비공식 앱\n입니다."
    // 카드(UILabel)는 "입힙\n니다."처럼 끊는다
    fun joined(i: Int) = !label && ((text[i] == '니' && text.getOrNull(i + 1) == '다' && text[i - 1].finalB()) ||
        (text[i] == '다' && text[i - 1] == '니' && i >= 2 && text[i - 2].finalB()))
    val cuts = (1 until text.length).filter { val a = text[it - 1]; val b = text[it]; (a.latin() && b.isHangul()) || (a.isHangul() && b.latin()) || joined(it) }
    if (cuts.isEmpty()) return this
    return buildAnnotatedString {
        var from = 0
        for (c in cuts) { append(subSequence(from, c)); append(if (joined(c)) ZWJ else ZWSP); from = c }
        append(subSequence(from, text.length))
    }
}
private const val ZWSP = '\u200B'
/** 줄을 못 끊게 한글 사이에 넣는 이음 문자 — 앞 글자 묶음에 붙어 자간이 더 붙지 않는다(한글 구간으로 친다) */
private const val ZWJ = '\u200D'
/** 한글 음절 = 0xAC00 + (초성×21 + 중성)×28 + 종성. 종성 ㅂ은 17번 */
private const val JONG_COUNT = 28
private const val JONG_B = 17

private fun Char.isHangul() = this in '\uAC00'..'\uD7A3' || this in '\u3131'..'\u318E'
internal fun String.hasHangul() = any { it.isHangul() }

internal fun AnnotatedString.iosGlyphs(base: FontWeight?, size: TextUnit, label: Boolean = false): AnnotatedString {
    val spans = spanStyles.filter { it.item.fontWeight != null }
    fun weightAt(i: Int) = spans.lastOrNull { i >= it.start && i < it.end }?.item?.fontWeight ?: base
    fun pairKern(i: Int) = if (i + 1 < text.length) PAIR_KERN[text.substring(i, i + 2)] ?: 0f else 0f
    fun latin(w: FontWeight?, kind: Int, i: Int, c: Char = text[i]) = SpanStyle(
        textGeometricTransform = TextGeometricTransform(
            latinScaleX((w ?: FontWeight.Normal).weight, size) * when (kind) { 1 -> DIGIT_INK; 5 -> if (label) PERCENT_INK_LABEL else PERCENT_INK; else -> 1f },
        ),
        letterSpacing = when (kind) {
            3 -> if (size.isSp && size.value < LABEL_SMALL_FROM) ((LABEL_SMALL_FROM - size.value) * LABEL_HANGUL_SPACE_PER_PT).em else TextUnit.Unspecified
            4 -> if (!size.isSp) TextUnit.Unspecified else if (label) ((LABEL_SPACE_ZERO - size.value) * LABEL_SPACE_PER_PT).em else UI_SPACE_EXTRA.em
            7 -> (-(TRACKING_FROM - max(size.value, HANGUL_GAP_FLOOR)) * HANGUL_GAP_PER_PT).em
            else -> if (!size.isSp) TextUnit.Unspecified else latinTracking(size, label, (w ?: FontWeight.Normal).weight, figure = kind == 1 || kind == 5)
                .plusEm(when (kind) { 1 -> DIGIT_SPACING + c.fit(); 5 -> if (!label) PERCENT_SPACING_UI else if (size.value >= LABEL_SMALL_FROM) PERCENT_SPACING_LABEL else 0f; 8 -> pairKern(i); else -> c.punctFit() })
        },
    )
    fun hangulAt(i: Int) = i in text.indices && text[i].isHangul()
    // 0 한글 · 1 숫자 · 5 "%" · 6 자리 보정 기호("/" "-") · 2 그 밖 · 카드 글자 띄어쓰기: 3 한글 사이(한글 글꼴 공백, 9pt 아래만 조금) · 4 그 밖(숫자·문장부호 옆 포함, 더 띄운다)
    // · 7 카드 밖 15pt 아래 한글 사이 띄어쓰기(좁힌다) · 8 카드 영문 깊은 커닝 쌍의 앞 글자
    fun kind(i: Int): Int {
        val c = text[i]
        val spaced = label || (size.isSp && size.value < UI_SPACE_BELOW && ((weightAt(i) ?: FontWeight.Normal).weight >= UI_SPACE_WEIGHT))
        val hangulGap = c == ' ' && hangulAt(i - 1) && hangulAt(i + 1)
        val uiGap = hangulGap && !label && size.isSp && size.value < TRACKING_FROM && (weightAt(i) ?: FontWeight.Normal).weight < TRACKING_MAX_WEIGHT
        return if (c.isHangul() || c == ZWJ) 0 else if (c == '%') 5 else if (c.isFigure()) 1 else if (c.punctFit() != 0f) 6 else if (uiGap) 7
            else if (label && pairKern(i) != 0f) 8
            else if (spaced && c.isWhitespace()) (if (hangulGap) 3 else 4) else 2
    }
    return AnnotatedString.Builder(this).apply {
        var i = 0
        while (i < text.length) {
            val k = kind(i)
            val w = weightAt(i)
            var j = i + 1
            while (k != 1 && k != 6 && k != 8 && j < text.length && kind(j) == k && weightAt(j) == w) j++ // 숫자·기호는 글자마다 자간이 달라 한 글자씩
            if (k == 0) {
                addStyle(SpanStyle(fontSize = HANGUL_SCALE.em, letterSpacing = hangulTracking(size, label, (w ?: FontWeight.Normal).weight)), i, j)
                if (w != null) addStyle(SpanStyle(fontWeight = FontWeight(hangulWeight(w.weight))), i, j)
            } else {
                addStyle(latin(w, k, i), i, j)
            }
            i = j
        }
    }.toAnnotatedString()
}

internal fun Modifier.iosLineBox(style: TextStyle, hangul: Boolean, label: Boolean = false): Modifier {
    if (!style.lineHeight.isSpecified || !style.fontSize.isSpecified) return this
    return layout { measurable, constraints ->
        val p = measurable.measure(constraints)
        val line = style.lineHeight.toPx()
        val lines = max(1, (p.height / line).toInt())
        val natural = style.fontSize.toPx() * SF_LINE_RATIO
        val target = ((lines - 1) * line + max(line, natural)).roundToInt()
        val h = if (constraints.hasFixedHeight || target >= p.height) p.height else max(target, constraints.minHeight)
        val lift = if (hangul) (style.fontSize.toPx() * HANGUL_LIFT).roundToInt() else 0
        // SwiftUI Text는 기본 줄 높이를 iPhone 픽셀(1/3pt) 위로 올린다 — 그 몫만큼 글자 아래가 크다(카드 UILabel은 칸이 고정이라 뺀다)
        val rise = if (label || constraints.hasFixedHeight) 0 else {
            val pt = natural / density
            ((ceil(pt * IOS_SCALE - CEIL_EPS) / IOS_SCALE - pt) * density).roundToInt()
        }
        // 칸보다 크면 자르지 않고 그대로 보고한다 — Compose가 가운데로 맞춘다(카드 글자 위치가 이 동작에 맞춰져 있다)
        layout(p.width, h + rise) { p.place(0, (h - p.height) / 2 - lift) }
    }
}
/** iPhone 3x — SwiftUI가 글자 상자를 맞추는 픽셀 격자. 14pt 16.71 → 17.0(+0.29), 16pt +0.24(빌드 상세 카드 제목·능력치 칸 1px, 3x 캡처) */
private const val IOS_SCALE = 3f
private const val CEIL_EPS = 0.001f
