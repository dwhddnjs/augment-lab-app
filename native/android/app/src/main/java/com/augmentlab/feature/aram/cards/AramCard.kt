package com.augmentlab.feature.aram.cards

import com.augmentlab.ui.design.LocalUiLabelText
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.core.headliners.StickerId
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.ui.cards.CardLayout
import com.augmentlab.ui.cards.RarityCardFrame
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.StatTextColors
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.headliner.HeadlinerAssets
import com.augmentlab.ui.headliner.HeadlinerLogo
import com.augmentlab.ui.headliner.markedText

/**
 * 칼바람 드래프트 카드 한 장 (RN `aram-card.tsx`) — [PickCard] 연출 위에 증강 카드와 카드당 1회 리롤 버튼.
 * [badge]·[footer]는 헤드라이너 표식(카드와 함께 움직인다). badge는 카드 상자 위에 겹친다([KdaBadge]·[WorldsBadge]·[StickerMark]),
 * footer는 카드 밑([StickerLabel]) — footer가 있으면 리롤 버튼 간격을 12 → 8로 줄인다(낮은 가로 화면 예산).
 */
@Composable
fun AramCard(
    augment: Augment,
    index: Int,
    cardWidth: Dp,
    exitMode: CardExitMode,
    entryMode: CardEntryMode,
    disabled: Boolean,
    rerolled: Boolean,
    hacked: Boolean,
    onPick: () -> Unit,
    onReroll: () -> Unit,
    modifier: Modifier = Modifier,
    badge: (@Composable BoxScope.() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (footer != null) Spacing.two else Spacing.double),
    ) {
        PickCard(index, exitMode, entryMode, disabled, onPick) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    RarityCardFrame(augment, cardWidth)
                    badge?.invoke(this)
                }
                footer?.invoke()
            }
        }
        RerollButton(used = rerolled, hacked = hacked, disabled = disabled || exitMode != CardExitMode.None, onClick = onReroll)
    }
}

// ── 헤드라이너 표식 (RN `card-marks.tsx`) — 가로 화면 예산에 맞춘 크기라 글자 크기 설정을 따르지 않는다.

/** K/DA 마크 높이(글로우 여백 포함, 폭 79). 더 키우면 카드 위 빈자리를 넘어 헤더에 붙는다. */
private val KDA_MARK_HEIGHT = 21.dp
/** Worlds 로고 폭(카드 폭 대비)과 그림 상자 중 윗변 위로 나가는 비율 — 인게임 21레벨 카드 캡처 비율 */
private const val WORLDS_MARK_WIDTH = 0.3f
private const val WORLDS_MARK_ABOVE = 0.55f

/** 효과 줄 글자 배치 — 한국어 최장 문구도 가장 좁은 칸에서 한 줄, 영어는 두 줄(줄 간격·위 여백을 줄여 같은 예산). */
private class StickerText(val lines: Int, val line: Float, val top: Dp)
private val StickerKo = StickerText(lines = 1, line = 13f, top = Spacing.one)
private val StickerEn = StickerText(lines = 2, line = 12f, top = Spacing.half)
private const val STICKER_FONT = 10f

/** K/DA 보너스 카드 위 마크. 카드 위 빈자리에 띄워 다른 라운드와 카드 위치가 같다. */
@Composable
fun BoxScope.KdaBadge() {
    HeadlinerLogo(
        HeadlinerId.Kda, KDA_MARK_HEIGHT,
        Modifier.align(Alignment.TopCenter).offset(y = -(KDA_MARK_HEIGHT + Spacing.half)),
        plain = true,
    )
}

/** 열혈 팬 21레벨 카드의 Worlds 로고 — 윗변 가운데에 걸친다. 빛나는 그림이라 라이트 모드에서도 칠하지 않는다. */
@Composable
fun BoxScope.WorldsBadge(cardWidth: Dp) {
    val mark = HeadlinerAssets.WorldsCardMark
    val width = cardWidth * WORLDS_MARK_WIDTH / mark.INK
    val height = width / mark.ASPECT
    Image(
        painterResource(mark.res), null,
        Modifier.align(Alignment.TopCenter).offset(y = -height * WORLDS_MARK_ABOVE).size(width, height),
        contentScale = ContentScale.Fit,
    )
}

/**
 * HEARTSTEEL 스티커 — 카드 좌상단 모서리에 걸친 멤버 얼굴, 10° 기울임. 펜타킬 스킬 카드 초상과 같은 자리.
 * 테두리는 카드 프레임과 같은 등급색 1. 대부분 어두운 카드 그림 위라 모드와 무관하게 다크 팔레트.
 */
@Composable
fun StickerMark(sticker: StickerId, rarity: Rarity) {
    Image(
        painterResource(HeadlinerAssets.stickerPortrait(sticker)), null,
        Modifier.offset(PORTRAIT_INSET, PORTRAIT_INSET).rotate(STICKER_TILT).size(PORTRAIT_SIZE)
            .clip(CircleShape).background(HeroOverlay.cardBase).border(1.dp, RarityColors.color(rarity, dark = true), CircleShape),
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop,
    )
}

private const val STICKER_TILT = 10f

/**
 * HEARTSTEEL 스티커 효과 — 카드 밑에 "멤버: 효과". 이름은 강조어 색(k), 효과는 스탯 구간만 그 스탯 색(모드 따라).
 * 스티커가 없는 카드도 같은 높이를 비워 리롤 버튼 줄을 맞춘다. 글자 폭은 카드 + 카드 간격으로 고정해 양옆 간격 절반씩 넘친다
 * (폭을 안 정하면 긴 문구가 카드 칸을 넓혀 얼굴·리롤 버튼이 카드에서 어긋난다).
 */
@Composable
fun StickerLabel(sticker: StickerId?, cardWidth: Dp) {
    // ponytail: 언어별 최장 문구를 재서 줄 수를 고정했다. 문구가 길어지면 재서 맞춰야 한다.
    val layout = if (LocalAppSettings.current.locale == AppLocale.ko) StickerKo else StickerEn
    // iOS `.frame(width: cardWidth + gap).frame(width: cardWidth)` — 칸은 카드 폭, 문구만 양옆으로 넘친다(칸이 넓으면 카드 사이가 벌어진다)
    val slot = Modifier.padding(top = layout.top).width(cardWidth).requiredWidth(cardWidth + CardLayout.gap).height((layout.line * layout.lines).dp)
    val text = sticker?.let { LocalGameData.current.headlinerTexts.stickers[it.id] }
    if (text == null) {
        Spacer(slot)
        return
    }
    val dark = LocalPalette.current.isDark
    val color = { key: String -> StatTextColors.color(key, dark) }
    // iOS 스티커 문구는 CardLabel(UILabel)
    CompositionLocalProvider(LocalUiLabelText provides true) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = color("k") ?: LocalPalette.current.text.primary, fontWeight = FontWeight.Bold)) { append(text.name) }
            append(": ")
            append(markedText(text.full, color))
        },
        slot,
        color = LocalPalette.current.text.primary,
        style = rnText(STICKER_FONT, layout.line, scales = false).copy(textAlign = TextAlign.Center),
        maxLines = layout.lines,
        overflow = TextOverflow.Ellipsis,
    )
    }
}

@Preview(name = "카드 3장 — 등장·선택·리롤", widthDp = 760, heightDp = 400)
@Composable
private fun AramCardsPreview() {
    val assets = LocalContext.current.assets
    val data = remember { GameData(AppLocale.ko) { f -> assets.open("data/$f").bufferedReader().use { it.readText() } } }
    ProvideAppSettings(remember { AppSettings(MemoryKeyValueStore()) }) {
        CompositionLocalProvider(LocalGameData provides data) {
            val anim = rememberCardPickAnim(3)
            var cards by remember { mutableStateOf(data.augmentPool.shuffled().take(3)) }
            var rerolled by remember { mutableStateOf(setOf<Int>()) }
            Column(Modifier.fillMaxSize().background(LocalPalette.current.surface.base)) {
                CardRow(Spacing.five) {
                    cards.forEachIndexed { i, aug ->
                        androidx.compose.runtime.key(anim.roundKey, aug.id) {
                            AramCard(
                                aug, i, 130.dp, anim.exitModes[i], anim.entryModes[i], disabled = anim.animating,
                                rerolled = i in rerolled, hacked = i == 2,
                                onPick = { anim.pick(i) { cards = data.augmentPool.shuffled().take(3); rerolled = emptySet(); false } },
                                onReroll = { anim.reroll(i) { cards = cards.toMutableList().also { it[i] = data.augmentPool.random() }; rerolled = rerolled + i } },
                                badge = when (i) {
                                    0 -> ({ KdaBadge() })
                                    1 -> ({ WorldsBadge(130.dp) })
                                    else -> ({ StickerMark(StickerId.Ezreal, aug.rarity) })
                                },
                                footer = { StickerLabel(if (i == 2) StickerId.Ezreal else null, 130.dp) },
                            )
                        }
                    }
                }
                Row(Modifier.padding(Spacing.three)) {
                    SkillCard(SkillKey.Q, data.champions.first().id, 0, 110.dp, CardExitMode.None, CardEntryMode.Fade, disabled = false, onPick = {})
                }
            }
        }
    }
}
