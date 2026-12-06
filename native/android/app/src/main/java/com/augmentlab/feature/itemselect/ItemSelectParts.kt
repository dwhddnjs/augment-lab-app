package com.augmentlab.feature.itemselect

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.Item
import com.augmentlab.core.data.championTagLabel
import com.augmentlab.core.storage.BuildHeadliner
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.cards.AugmentTile
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.headliner.HeadlinerSummary
import com.augmentlab.ui.items.ItemStatPanel
import com.augmentlab.ui.surface.GlassSurface
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable
import kotlin.math.floor
import kotlin.math.max

private const val NUM_COLS = 8
/** 셀 사이 간격 — 셀 크기를 역산할 때 같은 값을 쓴다. */
private val CELL_GAP = Spacing.one
private val MIN_CELL = 36.dp
/** 위·좌·우 테두리 — iOS처럼 그 두께만큼 칸을 안으로 들인다(안 들이면 그리드가 1 위·왼쪽으로 붙는다) */
private val GRID_BORDER = 1.dp
private val CHECK_BADGE = 12.dp
private const val CHECK_TEXT = 8f
private const val CHECK_LINE = 12f

private const val SLOT_COUNT = Item.MAX_PER_BUILD
/** 트레이 칸 — 아이콘 원본이 64px라 작게 둘수록 덜 늘어나 선명하다. */
private val SLOT = 40.dp
/** 그리드가 트레이에 가려지지 않게 비워 두는 높이 = 칸 + 위아래 패딩 */
private val TRAY_HEIGHT = SLOT + Spacing.two * 2
/** RN iOS 점선 = 선 두께 × 3 */
private val DASH = 3.dp
private const val PLUS_TEXT = 20f
private const val PLUS_LINE = 24f
/** Roboto "+"는 SF "+"보다 1dp 높게 앉는다(같은 칸, 같은 크기 10.3 — 다크 3x 캡처) */
private val PLUS_DROP = 1.dp

private const val AUG_COLS = 3
private val CHAMPION_ICON = 52.dp
private const val AUG_NAME_TEXT = 11f
private const val AUG_NAME_LINE = 14f

/** 위·왼쪽·오른쪽 1 테두리(아래는 없다) */
private fun Modifier.openBottomBorder(color: androidx.compose.ui.graphics.Color) = drawBehind {
    val w = GRID_BORDER.toPx()
    drawRect(color, size = Size(size.width, w))
    drawRect(color, size = Size(w, size.height))
    drawRect(color, topLeft = Offset(size.width - w, 0f), size = Size(w, size.height))
}

/**
 * 8열 아이템 그리드 (RN `item-grid.tsx`). 셀 = max(36, floor((폭 − 7×4) / 8)), 왼쪽부터 채운다.
 * 누르면 담기·빼기. 담긴 칸은 accent 2 테두리 + 체크 배지. 아래는 트레이 높이만큼 비운다.
 */
@Composable
internal fun ItemGrid(items: List<Item>, selectedIds: List<String>, onToggle: (Item) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val cdn = LocalGameData.current.cdn
    BoxWithConstraints(modifier.fillMaxSize().openBottomBorder(p.border.subtle).padding(start = Spacing.two + GRID_BORDER, end = Spacing.two + GRID_BORDER, top = GRID_BORDER)) {
        val cell = max(MIN_CELL.value, floor((maxWidth - CELL_GAP * (NUM_COLS - 1)).value / NUM_COLS)).dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = Spacing.two, bottom = TRAY_HEIGHT + Spacing.two * 2),
            verticalArrangement = Arrangement.spacedBy(CELL_GAP),
        ) {
            items.chunked(NUM_COLS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                    row.forEach { item ->
                        val selected = item.id in selectedIds
                        val border = if (selected) 2.dp else 1.dp
                        val shape = Radius.shape(Radius.sm)
                        Box(
                            Modifier.size(cell)
                                .pressable(PressedOpacity.TILE) { onToggle(item) }
                                .clip(shape)
                                .background(if (selected) p.accent.subtle else p.surface.raised)
                                .border(border, if (selected) p.accent.default else p.border.subtle, shape),
                            contentAlignment = Alignment.Center,
                        ) {
                            RemoteImage(
                                cdn.itemImageUrl(item.imageKey), Modifier.clip(shape),
                                size = cell - 4.dp, contentScale = ContentScale.Fit, contentDescription = item.name,
                            )
                            if (selected) {
                                // RN 절대 위치는 테두리 안쪽 기준 — 테두리 + 1
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(top = border + 1.dp, end = border + 1.dp)
                                        .size(CHECK_BADGE).background(p.accent.default, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("✓", style = rnText(CHECK_TEXT, CHECK_LINE), color = p.accent.onAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 담은 아이템 트레이 (RN `item-slot-grid.tsx`) — 항상 6칸, 왼쪽부터 쌓는다. 채운 칸을 누르면 뺀다. 빈 칸은 점선 + "+".
 * 표면은 `GlassSurface(edge)`(Android는 iOS 26 미만 폴백 = hairline 테두리).
 */
@Composable
internal fun ItemSlotTray(items: List<Item>, onRemove: (Item) -> Unit) {
    val p = LocalPalette.current
    val cdn = LocalGameData.current.cdn
    val shape = Radius.shape(Radius.sm)
    GlassSurface(shape = Radius.shape(Radius.lg), edge = true, seeThrough = p.ios.contentGlassBackdropFill) {
        Row(Modifier.padding(Spacing.two), horizontalArrangement = Arrangement.spacedBy(Spacing.one)) {
            repeat(SLOT_COUNT) { i ->
                val item = items.getOrNull(i)
                if (item != null) {
                    Box(
                        Modifier.size(SLOT).pressable(PressedOpacity.TILE) { onRemove(item) }
                            .clip(shape).background(p.surface.raised).border(1.dp, p.border.subtle, shape),
                    ) {
                        RemoteImage(cdn.itemImageUrl(item.imageKey), Modifier.fillMaxSize(), contentDescription = item.name)
                    }
                } else {
                    Box(
                        Modifier.size(SLOT).clip(shape).background(p.surface.base).drawBehind {
                            val w = 1.dp.toPx()
                            drawRoundRect(
                                p.border.subtle, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w),
                                cornerRadius = CornerRadius(Radius.sm.toPx() - w / 2),
                                style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH.toPx(), DASH.toPx()))),
                            )
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+", Modifier.offset(y = PLUS_DROP), style = rnText(PLUS_TEXT, PLUS_LINE), color = p.text.disabled)
                    }
                }
            }
        }
    }
}

/**
 * 오른쪽 3 패널 (RN `item-detail-panel.tsx`) — 챔피언(아이콘 52·이름·칭호·역할), 합산 스탯, 헤드라이너 compact, 증강 카드 3열.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ItemDetailPanel(
    champion: Champion?,
    selectedItems: List<Item>,
    picked: List<Augment>,
    headliner: BuildHeadliner?,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val data = LocalGameData.current
    val locale = LocalAppSettings.current.locale
    val t = L.t()
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = Spacing.double, end = Spacing.two, bottom = Spacing.five),
    ) {
        if (champion != null) {
            Row(
                Modifier.fillMaxWidth()
                    .drawBehind { drawRect(p.border.subtle, topLeft = Offset(0f, size.height - 1.dp.toPx()), size = Size(size.width, 1.dp.toPx())) }
                    .padding(bottom = Spacing.two),
                horizontalArrangement = Arrangement.spacedBy(Spacing.two),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val iconShape = Radius.shape(Radius.md)
                RemoteImage(
                    data.cdn.championSquareUrl(champion.imageKey),
                    Modifier.clip(iconShape).border(1.dp, p.border.default, iconShape),
                    size = CHAMPION_ICON,
                )
                Column(Modifier.weight(1f)) {
                    Text(champion.name, style = rnText(TypeStyle.Body), color = p.text.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(champion.title, style = rnText(TypeStyle.Caption), color = p.text.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        champion.tags.joinToString(" · ") { championTagLabel(it, locale) },
                        style = rnText(TypeStyle.Caption), color = p.text.disabled, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(Modifier.padding(top = Spacing.two)) {
                Text(t("stats"), Modifier.padding(bottom = Spacing.two), style = rnText(TypeStyle.Caption), color = p.text.tertiary)
                ItemStatPanel(champion.stats, selectedItems.map { it.stats })
            }
        }

        if (headliner != null) {
            HeadlinerSummary(headliner, Modifier.padding(top = Spacing.three), championId = champion?.id, compact = true)
        }

        if (picked.isNotEmpty()) {
            Column(Modifier.padding(top = Spacing.three)) {
                Text(t("augments"), Modifier.padding(bottom = Spacing.two), style = rnText(TypeStyle.Caption), color = p.text.tertiary)
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val size = floor((maxWidth - Spacing.two * (AUG_COLS - 1)).value / AUG_COLS).dp
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
                        picked.forEach { AugmentCard(it, size) }
                    }
                }
            }
        }
    }
}

/**
 * 증강 카드 (RN `items/components/augment-card.tsx`) — 어두운 타일 아이콘 + 이름 2줄.
 * 이름은 다크에선 희귀도 색, 라이트에선 `text.secondary`(라이트 희귀도 색은 11pt 글자 대비 4.5:1에 못 미친다).
 */
@Composable
private fun AugmentCard(augment: Augment, size: Dp) {
    val p = LocalPalette.current
    val data = LocalGameData.current
    Column(Modifier.width(size), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
        AugmentTile(augment.iconPath, augment.rarity, size, background = HeroOverlay.cardBase)
        Text(
            data.displayName(augment),
            style = rnText(AUG_NAME_TEXT, AUG_NAME_LINE).copy(textAlign = TextAlign.Center),
            color = if (p.isDark) RarityColors.color(augment.rarity, dark = true) else p.text.secondary,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}
