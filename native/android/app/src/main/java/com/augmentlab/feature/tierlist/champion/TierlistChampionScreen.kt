package com.augmentlab.feature.tierlist.champion

import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.surface.GlassCircleButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.TierRow
import com.augmentlab.core.data.championTagLabel
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.tierlist.Tierlist
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.cards.AugmentTile
import com.augmentlab.ui.common.TierMark
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TierColors
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.CompositionLocalProvider
import com.augmentlab.ui.surface.rememberBackdrop
import com.augmentlab.ui.surface.backdropSource
import com.augmentlab.ui.surface.LocalBackdrop
import com.augmentlab.ui.common.SheetInlineTitle
import com.augmentlab.ui.common.SheetTopEdge
import com.augmentlab.ui.common.rememberHeaderDarkness

// RN `features/tierlist/screens/tierlist-champion-screen.tsx` + components(header·augment·item·spell) + hooks(staged-expand).
// spec tierlist.md §2, design-system §3.7.

private val L = L10n(
    ko = mapOf(
        "screenTitle" to "챔피언 정보", "close" to "닫기", "notFound" to "이 챔피언의 티어 정보가 없습니다",
        "winRate" to "승률", "pickRate" to "픽률",
        "augments" to "증강", "showAll" to "모든 증강 보기", "showLess" to "증강 접기",
        "silver" to "실버", "gold" to "골드", "prismatic" to "프리즘",
        "items" to "아이템", "buildOrder" to "빌드 순서", "situational" to "상황별 아이템",
        "spellLabel" to "추천 스펠, 픽률 {pick}", "expanded" to "펼침", "collapsed" to "접힘",
    ),
    en = mapOf(
        "screenTitle" to "Champion Info", "close" to "Close", "notFound" to "No tier data for this champion",
        "winRate" to "Win", "pickRate" to "Pick",
        "augments" to "Augments", "showAll" to "Show all augments", "showLess" to "Show fewer augments",
        "silver" to "Silver", "gold" to "Gold", "prismatic" to "Prismatic",
        "items" to "Items", "buildOrder" to "Build Order", "situational" to "Situational",
        "spellLabel" to "Recommended spells, pick rate {pick}", "expanded" to "Expanded", "collapsed" to "Collapsed",
    ),
)

/** RN `ModalLargeTitleStyle` 28 — 챔피언 선택(A-23)에도 같은 값. 승격 후보. */
private const val LARGE_TITLE_SIZE = 28f
private const val LARGE_TITLE_LINE = 34f
/** iOS 26 시트 내비 바: 위 16에 닫기 유리 원 44 → 큰 제목 줄 상자 위 80 · 아래 본문까지 32.3 (2026-12-05 3x 캡처) */
private val ToolbarTop = Spacing.three
private val HeaderButton = 44.dp
private val TitleTop = 20.dp
private val TitleBottom = 24.3.dp
/** 본문 하단 여백 — 마지막 아이템 줄이 홈 인디케이터에 붙지 않게 */
private val BottomInset = 120.dp
private val TierBadge = 26.dp
private val PortraitBorder = 1.5.dp
private val AugIcon = 40.dp
private val AugBadge = 18.dp
private val CardTierLine = 2.5.dp
private val ItemIcon = 44.dp
private val SpellIcon = 24.dp

/** 그룹마다 기본으로 보여주는 개수 */
private const val PREVIEW_COUNT = 6
/** 펼칠 때 그룹마다 한 번에 붙이는 개수·간격 — 한 프레임에 100장 넘게 붙이면 끊긴다 */
private const val EXPAND_STEP = 12
private const val EXPAND_INTERVAL_MS = 50L
private const val CARD_FADE_MS = 220

/** 셸이 전체 높이 시트 안에 그린다. `key` = 챔피언 숫자 key. 다른 챔피언으로 다시 열면 펼침·스크롤이 새로 시작한다. */
@Composable
fun TierlistChampionScreen(key: String) {
    key(key) { ChampionDetail(key) }
}

@Composable
private fun ChampionDetail(championKey: String) {
    val router = LocalRouter.current
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val champion = data.championsByKey[championKey]
    val row = Tierlist.findRow(data.tierlist.aram, championKey)

    // 큰 제목이 올라간 정도 0…1 — 작은 제목·위 가장자리 효과가 따라 나타난다
    var titleHeight by remember { mutableIntStateOf(0) }
    val titleScroll = { if (titleHeight == 0) 0f else (scroll.value / titleHeight.toFloat()).coerceIn(0f, 1f) }
    val backdrop = rememberBackdrop()
    Box(Modifier.fillMaxSize().background(p.surface.base)) {
        // 본문은 헤더(닫기 유리 원 줄) 밑까지 깔린다 — iOS 26 시트 내비 바는 투명하다
        Column(
            Modifier.fillMaxSize().backdropSource(backdrop).background(p.surface.base).verticalScroll(scroll)
                .padding(start = Spacing.three, end = Spacing.three, top = ToolbarTop + HeaderButton, bottom = BottomInset),
            verticalArrangement = Arrangement.spacedBy(Spacing.two),
        ) {
            // 큰 제목은 본문과 함께 스크롤된다 — 맨 위로 가면(펼치기) 다시 보인다
            Text(
                t("screenTitle"), Modifier.onSizeChanged { titleHeight = it.height }.padding(top = TitleTop, bottom = TitleBottom),
                color = p.text.primary, style = rnText(LARGE_TITLE_SIZE, LARGE_TITLE_LINE, FontWeight.Bold),
            )
            if (champion != null && row != null) {
                Header(champion, row)
                AugmentSection(row) { scope.launch { scroll.animateScrollTo(0) } }
                ItemSection(row)
            } else {
                Text(
                    t("notFound"), Modifier.fillMaxWidth().padding(top = Spacing.five), color = p.text.tertiary,
                    style = rnText(TypeStyle.Body), textAlign = TextAlign.Center,
                )
            }
        }
        val darkness = rememberHeaderDarkness(backdrop, ToolbarTop, HeaderButton) { scroll.value }
        SheetTopEdge(backdrop, titleScroll) { darkness }
        // 챔피언을 못 찾아도 닫기는 있어야 빠져나간다. 딥링크로 열었으면 Router가 이미 티어리스트 탭을 골라 둔다.
        Box(Modifier.fillMaxWidth().padding(start = Spacing.three, end = Spacing.three, top = ToolbarTop).height(HeaderButton)) {
            CompositionLocalProvider(LocalBackdrop provides backdrop) {
                GlassCircleButton({ router.back() }, t("close"), Modifier.align(Alignment.CenterStart), backdrop = true, overDark = darkness) {
                    GlyphIcon(Glyph.Xmark, p.text.secondary)
                }
            }
            SheetInlineTitle(t("screenTitle"), titleScroll, darkness, Modifier.align(Alignment.Center))
        }
    }
}

/** 초상화(테두리는 등급색, 옆 글 세 줄 높이) + 티어 배지·이름 + 역할 + 승률·픽률 */
@Composable
private fun Header(champion: Champion, row: TierRow) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val locale = LocalAppSettings.current.locale
    val shape = RoundedCornerShape(Radius.lg)
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.three), verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(
            data.cdn.championSquareUrl(champion.imageKey),
            Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true).clip(shape)
                .border(PortraitBorder, TierColors.color(row.tier, p.isDark), shape),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalAlignment = Alignment.CenterVertically) {
                TierMark(row.tier, TypeStyle.Label, RoundedCornerShape(Radius.md), Modifier.size(TierBadge))
                Text(champion.name, color = p.text.primary, style = rnText(TypeStyle.Heading))
            }
            Text(champion.tags.joinToString(" · ") { championTagLabel(it, locale) }, color = p.text.secondary, style = rnText(TypeStyle.Caption))
            Text(
                buildAnnotatedString {
                    append("${t("winRate")} ${Tierlist.pct(row.score)}")
                    withStyle(SpanStyle(color = p.text.secondary)) { append(" · ${t("pickRate")} ${Tierlist.pct(row.sub)}") }
                },
                color = p.accent.default, style = rnText(TypeStyle.Label),
            )
        }
    }
}

/** 추천 증강 — 희귀도 그룹마다 6개, "모든 증강 보기"로 50ms마다 12개씩 펼친다. */
@Composable
private fun AugmentSection(row: TierRow, onExpand: () -> Unit) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val groups = Tierlist.augmentGroups(row, data)
    val largest = groups.maxOfOrNull { it.list.size } ?: 0
    var limit by remember { mutableIntStateOf(PREVIEW_COUNT) }
    val expanded = limit > PREVIEW_COUNT
    // 펼치기 시작하면 가장 큰 그룹이 다 보일 때까지 늘린다. 접으면(limit 6) 멈추고, 도중에 접으면 예약이 취소된다.
    LaunchedEffect(limit, largest) {
        if (limit <= PREVIEW_COUNT || limit >= largest) return@LaunchedEffect
        delay(EXPAND_INTERVAL_MS)
        limit += EXPAND_STEP
    }
    if (groups.isEmpty()) return

    Text(t("augments"), Modifier.padding(top = Spacing.three), color = p.text.primary, style = rnText(TypeStyle.Heading))
    groups.forEach { g ->
        Column(Modifier.padding(bottom = Spacing.two), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
            Text(t(g.rarity.name.lowercase()), color = p.text.secondary, style = rnText(TypeStyle.Label))
            // 2열 — gap을 뺀 절반씩(RN 48%보다 오른쪽 끝이 버튼과 맞는다)
            g.list.take(limit).withIndex().chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
                    pair.forEach { (i, e) ->
                        key(e.augment.id) { AugmentCard(e, g.rarity, fade = i >= PREVIEW_COUNT, Modifier.weight(1f)) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    if (largest > PREVIEW_COUNT) {
        val shape = RoundedCornerShape(Radius.lg)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(p.surface.raised)
                .border(1.dp, p.border.subtle, shape)
                // 펼칠 때만 맨 위로 — 증강이 버튼 자리에서 쏟아지면 어지럽다. 접을 땐 버튼이 화면에 남는다.
                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                    if (!expanded) onExpand()
                    limit = if (expanded) PREVIEW_COUNT else PREVIEW_COUNT + EXPAND_STEP
                }
                .semantics { stateDescription = t(if (expanded) "expanded" else "collapsed") }
                .padding(vertical = Spacing.two),
            contentAlignment = Alignment.Center,
        ) {
            // label(14) 굵기·줄높이는 두고 글자만 caption 크기 — 버튼 높이 38
            Text(
                t(if (expanded) "showLess" else "showAll"), color = p.text.secondary,
                style = rnText(TypeStyle.Caption.size, TypeStyle.Label.lineHeight, TypeStyle.Label.weight),
            )
        }
    }
}

/** 카드 한 장 — 아이콘(하단에 등급 배지) + 이름 2줄, 오른쪽 선은 등급색. 펼쳐서 새로 붙은 카드는 220ms 페이드. */
@Composable
private fun AugmentCard(entry: Tierlist.TierAugment, rarity: Rarity, fade: Boolean, modifier: Modifier) {
    val p = LocalPalette.current
    val tier = Tierlist.augTier(entry.tier)
    val tierColor = TierColors.color(tier, p.isDark)
    val alpha = remember { Animatable(if (fade) 0f else 1f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, tween(CARD_FADE_MS)) } // 시스템 "애니메이션 끄기"면 바로 붙는다
    Row(
        modifier
            .graphicsLayer { this.alpha = alpha.value }
            .clip(RoundedCornerShape(Radius.lg))
            .background(p.surface.raised)
            // 오른쪽 선만 등급색(희귀도색은 아이콘·배지 테두리가 맡는다)
            .drawBehind {
                val w = CardTierLine.toPx()
                drawRect(tierColor, Offset(size.width - w, 0f), Size(w, size.height))
            }
            .padding(Spacing.two),
        horizontalArrangement = Arrangement.spacedBy(Spacing.two),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            AugmentTile(entry.augment.iconPath, rarity, AugIcon, background = HeroOverlay.cardBase)
            // 아이콘 하단 가운데에 걸친 증강 등급(아이콘 밖으로 8 — 카드 padding 안)
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = Spacing.two)
                    .size(AugBadge)
                    .background(p.surface.sunken, CircleShape)
                    .border(1.dp, RarityColors.color(rarity, dark = true), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(tier.name, color = tierColor, style = rnText(10f, 14f, FontWeight.ExtraBold)) }
        }
        Text(
            entry.augment.name, Modifier.weight(1f), color = p.text.primary,
            style = rnText(TypeStyle.Caption), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 아이템 — 제목(오른쪽 끝에 추천 스펠) + 빌드 순서 + 상황별. 셋 다 비면 섹션째 뺀다. */
@Composable
private fun ItemSection(row: TierRow) {
    val p = LocalPalette.current
    val t = L.t()
    if (row.build.isEmpty() && row.situational.isEmpty() && row.spells.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.four),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(t("items"), color = p.text.primary, style = rnText(TypeStyle.Heading))
        SpellPill(row)
    }
    ItemGrid(t("buildOrder"), row.build)
    ItemGrid(t("situational"), row.situational)
}

/** 최다 스펠 조합 + 픽률. 스크린리더는 묶음 하나로 "추천 스펠, 픽률 x"만 읽는다. 아이콘이 없으면 숨긴다. */
@Composable
private fun SpellPill(row: TierRow) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val paths = row.spells.map { data.tierlist.spellIcons["$it"] }
    if (paths.isEmpty() || paths.any { it == null }) return
    val pick = Tierlist.pct(row.spellPick)
    val iconShape = RoundedCornerShape(Radius.sm)
    Row(
        Modifier
            .clip(RoundedCornerShape(Radius.md))
            .background(p.surface.raised)
            .clearAndSetSemantics { contentDescription = t("spellLabel").replace("{pick}", pick) }
            .padding(start = Spacing.one, top = Spacing.one, bottom = Spacing.one, end = Spacing.two),
        horizontalArrangement = Arrangement.spacedBy(Spacing.one),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        paths.forEach { path ->
            RemoteImage(Cdn.cdragonIconUrl(path!!), Modifier.clip(iconShape).border(1.dp, p.border.subtle, iconShape), size = SpellIcon)
        }
        Text(pick, color = p.accent.default, style = rnText(TypeStyle.Label))
    }
}

/** 아이콘만 격자(이름은 스크린리더 라벨). 사전에 없는 id는 건너뛰고, 그릴 게 없으면 라벨까지 숨긴다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemGrid(label: String, ids: List<String>) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val items = ids.mapNotNull { data.tierItemsById[it] }
    if (items.isEmpty()) return
    val shape = RoundedCornerShape(Radius.md)
    Column(Modifier.padding(bottom = Spacing.two), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
        Text(label, color = p.text.secondary, style = rnText(TypeStyle.Label))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
            items.forEach { item ->
                RemoteImage(
                    Cdn.cdragonIconUrl(item.iconPath),
                    Modifier.clip(shape).border(1.dp, p.border.subtle, shape),
                    size = ItemIcon, contentDescription = item.name,
                )
            }
        }
    }
}
