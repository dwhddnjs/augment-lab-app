package com.augmentlab.feature.aram.cards

import com.augmentlab.ui.design.LocalUiLabelText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.core.text.parseMarked
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.ui.cards.CardArt
import com.augmentlab.ui.cards.CardLayout
import com.augmentlab.ui.cards.cardShadow
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.SkillCardColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.hasHangul
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.headliner.HeadlinerAssets
import com.augmentlab.ui.headliner.get

private val LOGO_SIZE = 40.dp
/** 챔피언 얼굴 — 좌상단 꼭짓점에서 INSET만큼 밖으로 걸친다. HEARTSTEEL 스티커([StickerMark])도 같은 자리. */
internal val PORTRAIT_SIZE = 32.dp
internal val PORTRAIT_INSET = -Spacing.one
private val PORTRAIT_RING = 1.5.dp
private val SWIRL_SIZE = 74.dp
private val ICON_SIZE = 34.dp
/** 이름은 증강 카드와 같은 12. 설명은 문양 아래 공간이 좁아 8. 키 9. */
private const val NAME_TEXT = 12f
private const val NAME_LINE = 14f
/** 영어 이름·본문 글자가 iOS보다 0.4~0.6 높다(3x 캡처, 아이콘은 같음. 한국어는 맞다) — 그리기만 내린다 */
private val TEXT_DROP = 0.5.dp
/** 한국어는 이름·본문 줄이 모두 0.33 낮았다(3x, 10차 글자 상자 뒤) — 1px 올린다 */
private val TEXT_LIFT_HANGUL = (-0.33).dp
private const val BODY_TEXT = 8f
private const val BODY_LINE = 12f
private const val KEY_TEXT = 9f
private const val KEY_LINE = 11f

/**
 * 펜타킬 스킬 강화 카드 (RN `skill-card.tsx`) — 게임 카드 원본(배경·골드 프레임·문양)을 쌓는다. 그림자는 골드 증강과 같다.
 * 스킬 아이콘은 DDragon 원본이 64px라 크게 키우면 깨진다 — 게임처럼 문양 안에 작게. 글자 크기 설정을 따르지 않는다.
 */
@Composable
fun SkillCard(
    skill: SkillKey,
    championId: String?,
    index: Int,
    cardWidth: Dp,
    exitMode: CardExitMode,
    entryMode: CardEntryMode,
    disabled: Boolean,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val data = LocalGameData.current
    val texts = data.headlinerTexts
    val champion = championId?.let { data.championsById[it] }
    val spell = championId?.let { data.championSpells[it] }?.get(skill)
    val keyLabel = skill.id.uppercase()
    val spellName = spell?.name ?: keyLabel
    val bodyStyle = rnText(BODY_TEXT, BODY_LINE, scales = false).copy(textAlign = TextAlign.Center, lineBreak = LineBreak.Simple)
    val drop = if (texts.skillTitle.hasHangul()) TEXT_LIFT_HANGUL else TEXT_DROP

    PickCard(index, exitMode, entryMode, disabled, onPick, modifier) {
        Box(
            Modifier.size(cardWidth, CardLayout.height(cardWidth))
                .cardShadow(Rarity.Gold, cardWidth, LocalPalette.current.isDark),
        ) {
            CardArt(Rarity.Gold, cardWidth)

            // iOS는 카드 글자를 전부 CardLabel(UILabel)로 그린다
            CompositionLocalProvider(LocalUiLabelText provides true) {
            Column(
                Modifier.fillMaxSize().padding(top = Spacing.four, start = Spacing.three + Spacing.half, end = Spacing.three + Spacing.half),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(SWIRL_SIZE), contentAlignment = Alignment.Center) {
                    Image(
                        painterResource(HeadlinerAssets.SkillCardArt.swirl), null, Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(SkillCardColors.swirl),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                        Box(Modifier.padding(top = Spacing.one).size(ICON_SIZE)) {
                            if (spell != null) {
                                RemoteImage(data.cdn.spellImageUrl(spell.image), size = ICON_SIZE, contentDescription = spell.name)
                            }
                            Image(painterResource(HeadlinerAssets.SkillCardArt.iconFrame), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                        }
                        Text("[$keyLabel]", style = rnText(KEY_TEXT, KEY_LINE, scales = false), color = SkillCardColors.key)
                    }
                }

                Text(
                    texts.skills[skill.id].orEmpty(), Modifier.padding(top = Spacing.one).offset(y = drop),
                    style = rnText(NAME_TEXT, NAME_LINE, FontWeight.Bold, scales = false),
                    color = HeroOverlay.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )

                Column(Modifier.padding(top = Spacing.one).offset(y = drop), verticalArrangement = Arrangement.spacedBy(Spacing.half), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        hangulWordMarked(texts.skillTitle.replace("{spell}", spellName)),
                        style = bodyStyle, color = SkillCardColors.body, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Text(hangulWordMarked(texts.skillBonus.replace("{spell}", spellName)), style = bodyStyle, color = SkillCardColors.body)
                }
            }
            }

            if (champion != null) {
                RemoteImage(
                    data.cdn.championSquareUrl(champion.imageKey),
                    Modifier.offset(PORTRAIT_INSET, PORTRAIT_INSET).clip(CircleShape).border(PORTRAIT_RING, SkillCardColors.portraitRing, CircleShape),
                    size = PORTRAIT_SIZE,
                )
            }
            Image(
                painterResource(HeadlinerAssets.logo(HeadlinerId.Pentakill).res), null,
                Modifier.align(Alignment.TopCenter).offset(y = -LOGO_SIZE / 2).size(LOGO_SIZE),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

private val HANGUL = '가'..'힣'

/**
 * `[e]강화[/e]` 표시를 [SkillCardColors.mark] 색으로 칠하고, 한글 단어 안에서 줄이 갈리지 않게 음절 사이에 WORD JOINER(U+2060)를 넣는다
 * (RN `lineBreakStrategyIOS="hangul-word"`). 표시 경계를 넘어 붙은 음절("[s]스킬[/s]을")도 잇는다.
 * 승격 후보: `ui/cards`의 이름 줄바꿈과 같은 방법 → 공용 헬퍼로.
 */
private fun hangulWordMarked(text: String): AnnotatedString = buildAnnotatedString {
    var last: Char? = null
    for (part in parseMarked(text)) {
        val joined = buildString {
            for (c in part.text) {
                if (last in HANGUL && c in HANGUL) append('⁠')
                append(c)
                last = c
            }
        }
        val color: Color? = part.mark?.let(SkillCardColors::mark)
        if (color == null) append(joined) else withStyle(SpanStyle(color = color)) { append(joined) }
    }
}
