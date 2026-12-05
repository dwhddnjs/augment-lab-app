package com.augmentlab.ui.cards

import com.augmentlab.ui.design.hasHangul
import androidx.compose.foundation.layout.requiredWidth
import com.augmentlab.ui.design.iosGlyphs
import com.augmentlab.ui.design.LocalUiLabelText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.R
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.text.cleanAugmentDescription
import com.augmentlab.infra.images.AugmentImage
import com.augmentlab.ui.design.AugmentCardColors
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Palette
import com.augmentlab.ui.design.ProvidePalette
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.alpha
import com.augmentlab.ui.design.rnText
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/** 카드 행 배치 상수와 카드 폭 계산 (RN `rarity-card-frame.tsx`). spec/design-system.md §2.6. */
object CardLayout {
    /** 카드 비율(세로/가로). 프레임을 쓰지 않는 아이템·프리즘 카드도 이 비율을 따른다. */
    const val ASPECT = 14f / 9f
    /** 모서리 반경(카드 폭 대비). Radius 토큰이 아니라 프레임 그림의 모서리 비율이다. 그림자·체크 베일도 이걸 쓴다. */
    const val CORNER = 0.07f
    /** 카드 높이의 화면 세로 대비 상한 — 헤더와 아래 리롤 버튼 자리를 남긴다. */
    const val HEIGHT_RATIO = 0.56f
    /** 카드 행 좌우 여백 */
    val rowPad = Spacing.four
    /** 드래프트 카드 사이 간격 */
    val gap = Spacing.four

    /**
     * 카드 한 장 폭 — 가로 [count]장(보통 3, 마에스트로 4)이 들어가는 폭과 화면 높이 상한 중 작은 쪽(RN `cardWidthFor`).
     * 화면 크기는 **창 전체**(시스템 바·안전 영역 포함)를 넣는다 — RN이 그렇다. 안전 영역을 빼면 카드가 ≈4% 작아진다(I-41-06).
     */
    fun cardWidth(screenWidth: Dp, screenHeight: Dp, gap: Dp = this.gap, heightRatio: Float = HEIGHT_RATIO, count: Int = 3): Dp {
        val byWidth = floor((screenWidth - rowPad * 2 - gap * (count - 1)).value / count)
        val byHeight = floor(screenHeight.value * heightRatio / ASPECT)
        return minOf(byWidth, byHeight).dp
    }

    fun height(width: Dp) = (width * ASPECT).rounded()
    fun shape(width: Dp) = RoundedCornerShape(width * CORNER)
}

/** JS `Math.round`와 같은 반올림(.5는 올림) */
private fun Dp.rounded() = value.roundToInt().dp

/** 게임 증강 카드 원본 그림(배경 + 등급 프레임). 카드 모서리로 잘라 그린다. 펜타킬 스킬 카드도 이걸(골드) 쓴다. */
@Composable
fun CardArt(rarity: Rarity, width: Dp, modifier: Modifier = Modifier) {
    val frame = when (rarity) {
        Rarity.Silver -> R.drawable.augment_card_frame_silver
        Rarity.Gold -> R.drawable.augment_card_frame_gold
        Rarity.Prismatic -> R.drawable.augment_card_frame_prismatic
    }
    // 아이콘 뒤 소용돌이 문양은 깔지 않는다 — 아수라장 증강 `_large` 아이콘에 이미 그려져 있다.
    Box(modifier.size(width, CardLayout.height(width)).clip(CardLayout.shape(width))) {
        Image(painterResource(R.drawable.augment_card_bg), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Image(painterResource(frame), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
    }
}

/**
 * 등급색 카드 그림자 (RN `cardShadow`). 라이트는 네 변에 고르게(아랫변 어두운 띠와 겹쳐 두꺼워지지 않게), 다크는 등급색 빛 두 겹.
 * 두 겹은 각자 모양의 그림자다(서로의 그림자를 다시 번지지 않는다). 펜타킬 스킬 카드는 골드를 넘긴다.
 */
fun Modifier.cardShadow(rarity: Rarity, width: Dp, dark: Boolean): Modifier {
    val layers: List<Pair<Dp, Color>> = if (!dark) {
        val c = AugmentCardColors.lightShadowHex(rarity).alpha(AugmentCardColors.LIGHT_SHADOW_ALPHA)
        listOf(2.dp to c, 10.dp to c)
    } else {
        val g = AugmentCardColors.darkGlow(rarity)
        val blur = { k: Float -> ((width.value * k * 10).roundToInt() / 10f).dp } // RN toFixed(1)
        listOf(blur(0.012f) to g.hex.alpha(g.inner), blur(0.056f) to g.hex.alpha(g.outer))
    }
    val shape = CardLayout.shape(width)
    return layers.fold(this) { m, (blur, c) ->
        m.dropShadow(shape) {
            radius = cssBlurToMaskRadius(blur.toPx())
            color = c
        }
    }
}

/**
 * CSS `box-shadow` blur(px) → Compose 그림자 반경(px). CSS는 가우시안 σ = blur / 2,
 * Compose `dropShadow`는 반경을 `BlurMaskFilter`에 그대로 넘기고 Skia가 σ = 0.57735·r + 0.5 로 바꾼다.
 */
private fun cssBlurToMaskRadius(blurPx: Float) = max(0f, (blurPx / 2 - 0.5f) / 0.57735f)

/** 글자 크기(dp 값). 인게임 비율이 아니다 — 그대로 줄이면 설명이 6.6pt라 폰에서 안 읽힌다. 설명 줄 간격은 글자의 1.4배 안팎. */
private class TextSpec(val name: Float, val desc: Float, val descLine: Float, val gap: Dp)
private val NormalText = TextSpec(name = 12f, desc = 9f, descLine = 12.5f, gap = Spacing.one)
/** 커스텀 그리드는 카드가 좁아 8pt로는 1.4배 간격이 안 들어가 7.5pt */
private val CompactText = TextSpec(name = 10f, desc = 7.5f, descLine = 10.5f, gap = Spacing.one)

/**
 * Android 줄 높이는 3x에서 정수 px로 올림된다(설명 12.5 → 12.67) — 글자가 첫 줄 1.0 높게 시작해 줄마다 0.17씩 내려온다.
 * 오차를 위아래로 나누게 0.65 내린다. 한글 글리프(Noto) 좌우 여백이 넓어 iOS가 넣는 마지막 음절이 0.2 넘쳐 내려가던 것은
 * 가운데 정렬 그대로 칸을 0.4 넓혀 받는다("피해를 입힙").
 */
private val TEXT_DROP = 0.65.dp
/** 작은 카드(커스텀)는 이름이 맞고 설명이 0.7 낮았다 — 반만 내린다 */
private val TEXT_DROP_COMPACT = 0.3.dp
private val TEXT_SLACK = 0.4.dp

/** 이름 줄 상자 윗선 → 한글 글자 윗선(글자 크기 대비). RN에서 재서 맞춘 값. */
private const val NAME_INK_TOP = 0.18f

/** 설명 속 골드 금액("250골드", "250 gold") — 등급과 무관하게 금색 굵게 */
private val AMOUNT = Regex("""\d[\d,]*\s*(?:골드|gold|원)""", RegexOption.IGNORE_CASE)

/** 한글 음절 사이에 WORD JOINER(U+2060, 폭 0)를 넣어 단어 안에서 줄이 갈리지 않게 한다 — RN `lineBreakStrategyIOS="hangul-word"`. */
private val HANGUL_GAP = Regex("(?<=[가-힣])(?=[가-힣])")
private fun keepHangulWords(s: String) = s.replace(HANGUL_GAP, "⁠")

/**
 * 증강 카드 (RN `RarityCardFrame`). spec/design-system.md §2.7.
 * 배치는 실제 칼바람 카드 3장을 재서 얻은 비율 — 크기는 폭(W), 세로 위치는 높이(H) 기준(프레임이 높이에 맞춰 늘어난다).
 * 카드 글자는 글자 크기 설정을 따르지 않는다(RN `allowFontScaling={false}`) — 배치가 글자 크기에 맞춰져 있다.
 *
 * @param compact 커스텀 그리드용 — 작은 글자, 그림자 없음(카드가 촘촘히 붙는다). 배치는 폭 비례라 그대로.
 */
@Composable
fun RarityCardFrame(augment: Augment, cardWidth: Dp, modifier: Modifier = Modifier, compact: Boolean = false) {
    val w = cardWidth
    val h = CardLayout.height(w)
    val iconSize = (w * 0.5f).rounded()
    val spec = if (compact) CompactText else NormalText
    val nameLine = spec.name * 1.2f
    val textTop = h * 0.459f - (NAME_INK_TOP * spec.name).dp
    val textBottom = h * 0.9f
    val side = w * 0.14f
    val textWidth = w - side * 2

    // 줄바꿈은 UILabel처럼 앞에서부터 채운다(Simple). 기본(HighQuality)은 줄을 고르게 맞추느라 RN과 다른 자리에서 끊는다.
    val nameStyle = rnText(spec.name, nameLine, FontWeight.Bold, scales = false)
        .copy(color = HeroOverlay.textPrimary, textAlign = TextAlign.Center, lineBreak = LineBreak.Simple)
    val descStyle = rnText(spec.desc, spec.descLine, scales = false)
        .copy(color = HeroOverlay.textSecondary, textAlign = TextAlign.Center, lineBreak = LineBreak.Simple)

    val name = keepHangulWords(augment.name)
    // 이름이 두 줄이면 설명 한 줄을 내준다(고정 높이 상자라 넘치면 마지막 줄이 잘린다). RN은 onTextLayout 뒤 다시 그리지만 여기선 미리 잰다.
    val maxWidth = with(LocalDensity.current) { textWidth.roundToPx() }
    val nameLines = rememberTextMeasurer().measure(AnnotatedString(name).iosGlyphs(nameStyle.fontWeight, nameStyle.fontSize, label = true), nameStyle, constraints = Constraints(maxWidth = maxWidth)).lineCount.coerceAtMost(2)
    val descLines = max(1, floor((textBottom - textTop - (nameLine * nameLines).dp - spec.gap).value / spec.descLine).toInt())

    Box(
        modifier
            .size(w, h)
            .then(if (compact) Modifier else Modifier.cardShadow(augment.rarity, w, LocalPalette.current.isDark))
            .semantics(mergeDescendants = true) {},
    ) {
        CardArt(augment.rarity, w)

        AugmentImage(
            iconPath = augment.iconPath,
            size = iconSize,
            tint = RarityColors.color(augment.rarity, dark = true), // 카드 안은 모드와 무관하게 어둡다
            fallbackGlyph = Mci(RarityColors.glyph(augment.rarity)),
            modifier = Modifier.offset(x = (w - iconSize) / 2, y = h * 0.227f - iconSize / 2),
        )

        // iOS 카드 글자는 CardLabel(UILabel) — SwiftUI 글자보다 넓다
        CompositionLocalProvider(LocalUiLabelText provides true) {
        Column(
            Modifier.offset(x = side - TEXT_SLACK / 2, y = textTop + if (compact) TEXT_DROP_COMPACT else TEXT_DROP).size(textWidth + TEXT_SLACK, textBottom - textTop).clipToBounds(),
            verticalArrangement = Arrangement.spacedBy(spec.gap),
        ) {
            Text(name, Modifier.fillMaxWidth(), style = nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val desc = description(augment.description)
            val laid = desc.iosLaidOut(spec.desc, iosPixelWidth(side, textWidth), descLines)
            Text(
                laid ?: desc, if (laid != null) Modifier.requiredWidth(textWidth + TEXT_SLACK + LINE_ROOM) else Modifier.fillMaxWidth(),
                style = descStyle, maxLines = descLines, overflow = TextOverflow.Ellipsis,
            )
        }
        }
    }
}

/**
 * 영어 설명은 iOS(SF)가 끊는 자리([iosCardBreaks])에서 미리 줄을 끊고, 상자를 [LINE_ROOM]만큼 넓혀 Roboto가 다시 끊지 못하게 한다 — 가운데 정렬이라 보이는 자리는 그대로.
 * 한국어는 지금 줄바꿈이 iOS와 같아 그대로 둔다. ponytail: 줄이 칸보다 많아 말줄임이 붙는 설명도 그대로 — iOS 말줄임 자리까지 맞출 일이 생기면 그때.
 */
private fun AnnotatedString.iosLaidOut(size: Float, width: Float, maxLines: Int): AnnotatedString? {
    if (text.hasHangul()) return null
    val bold = spanStyles.filter { it.item.fontWeight == FontWeight.Bold }
    val breaks = iosCardBreaks(text, { i -> bold.any { i >= it.start && i < it.end } }, size, width) ?: return null
    if (breaks.size + text.count { it == '\n' } + 1 > maxLines) return null
    return buildAnnotatedString {
        var from = 0
        for (b in breaks) {
            val space = text[b - 1] == ' '
            append(this@iosLaidOut.subSequence(from, if (space) b - 1 else b)); append('\n'); from = b
        }
        append(this@iosLaidOut.subSequence(from, text.length))
    }
}
/**
 * iOS는 카드 글자 상자(UILabel)를 3x 화소 경계에 맞춘다 — 왼쪽 side와 오른쪽 side + 폭을 각각 1/3pt로 반올림. 폭 103.68이 104.0이 되어
 * 간지럼 괴물 "deal 5-50 bonus magic"(SF 103.75)이 한 줄에 들어간다. ponytail: 3x 아이폰 기준(2x 기기는 반올림 자리가 다르다)
 */
private fun iosPixelWidth(side: Dp, width: Dp) = (Math.round((side + width).value * IOS_SCALE) - Math.round(side.value * IOS_SCALE)) / IOS_SCALE
private const val IOS_SCALE = 3f
/** iOS 자리에서 끊은 줄이 Roboto로 조금 넓어도(2% 안팎) 다시 끊기지 않을 여유 */
private val LINE_ROOM = 8.dp

private fun description(raw: String): AnnotatedString {
    val text = cleanAugmentDescription(raw)
    return buildAnnotatedString {
        append(text)
        for (m in AMOUNT.findAll(text)) {
            addStyle(SpanStyle(color = AugmentCardColors.amount, fontWeight = FontWeight.Bold), m.range.first, m.range.last + 1)
        }
    }
}

@Preview(name = "카드 3종 × 일반·compact", widthDp = 420)
@Composable
private fun RarityCardFramePreview() {
    val assets = LocalContext.current.assets
    val data = GameData(AppLocale.ko) { f -> assets.open("data/$f").bufferedReader().use { it.readText() } }
    val samples = Rarity.entries.mapNotNull { r -> data.augmentPool.firstOrNull { it.rarity == r } }
    Column {
        for (dark in listOf(false, true)) ProvidePalette(dark) {
            Column(
                Modifier.background(Palette.of(dark).surface.base).padding(Spacing.four),
                verticalArrangement = Arrangement.spacedBy(Spacing.four),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(CardLayout.gap)) { samples.forEach { RarityCardFrame(it, 110.dp) } }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two)) { samples.forEach { RarityCardFrame(it, 90.dp, compact = true) } }
            }
        }
    }
}
