package com.augmentlab.feature.custom.pick

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.custom.CustomDraft
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.cards.CardLayout
import com.augmentlab.ui.cards.RarityCardFrame
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.items.ItemFilterBarWidth
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable

private val L = L10n(
    ko = mapOf("all" to "전체", "silver" to "실버", "gold" to "골드", "prismatic" to "프리즘", "empty" to "결과 없음"),
    en = mapOf("all" to "All", "silver" to "Silver", "gold" to "Gold", "prismatic" to "Prism", "empty" to "No results"),
)

private const val COLUMNS = 3
private val PAD = Spacing.two
private val GAP = Spacing.two
private val MIN_CARD = 72.dp

/**
 * 커스텀 화면 왼쪽(6.5) — 티어 레일 + 증강 카드 3열 그리드 (RN `augment-pick-grid.tsx`).
 * 카드를 길게 눌러 오른쪽 패널로 끌면 담긴다(빠른 모드면 탭 한 번). 끄는 조작은 [dragCell]이 맡는다.
 *
 * @param bottomInset 내비게이션 바 높이. 그리드가 화면 끝까지 흐르므로 여기서 띄운다.
 */
@Composable
fun AugmentPickGrid(draft: MutableState<CustomDraft>, drag: PickDrag, bottomInset: Dp, modifier: Modifier = Modifier) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val d = draft.value
    val list = d.list(data)
    val picked = d.pickedIds

    Row(modifier) {
        TierRail(d.tier, t) { draft.value = draft.value.copy(tier = it) }

        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().border(hairline(), p.border.subtle).clipToBounds()) {
            // 내리지 않는다 — 버린 소수가 열 수만큼 쌓여 오른쪽 여백만 넓어진다.
            val card = max(MIN_CARD, (maxWidth - PAD * 2 - GAP * (COLUMNS - 1)) / COLUMNS)
            if (list.isEmpty()) {
                Text(
                    t("empty"),
                    Modifier.align(Alignment.TopCenter).padding(top = Spacing.six),
                    color = p.text.tertiary,
                    style = rnText(TypeStyle.Caption),
                )
            } else {
                LazyVerticalGrid(
                    GridCells.Fixed(COLUMNS),
                    contentPadding = PaddingValues(start = PAD, top = PAD, end = PAD, bottom = PAD + bottomInset),
                    horizontalArrangement = Arrangement.spacedBy(GAP),
                    verticalArrangement = Arrangement.spacedBy(GAP),
                ) {
                    items(list, key = { it.id }) { AugmentCell(it, card, it.id in picked, d.quickMode, drag) }
                }
            }
        }
    }
}

@Composable
private fun AugmentCell(augment: Augment, width: Dp, checked: Boolean, quickMode: Boolean, drag: PickDrag) {
    val payload = DragPayload.AugmentPayload(augment)
    Box(
        Modifier
            .then(if (quickMode) Modifier.pressable(PressedOpacity.TILE) { drag.commit(payload) } else Modifier)
            // 이미 담긴 카드는 끌 수 없다
            .dragCell(payload, enabled = !quickMode && !checked, drag = drag),
    ) {
        RarityCardFrame(augment, width, compact = true)
        // 담긴 카드는 눌러 앉힌다 — 체크 배지만으로는 훑어볼 때 안 보인다.
        if (checked) {
            Box(Modifier.matchParentSize().background(HeroOverlay.tileBg, CardLayout.shape(width)))
            CheckBadge(16.dp, 10f, 14f, Modifier.align(Alignment.TopEnd).padding(Spacing.one))
        }
    }
}

/** 담김 체크 — 증강 카드 16 · 아이템 칸 12 */
@Composable
internal fun CheckBadge(size: Dp, mark: Float, line: Float, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(modifier.size(size).background(p.accent.default, CircleShape), contentAlignment = Alignment.Center) {
        Text("✓", color = p.accent.onAccent, style = rnText(mark, line, FontWeight.Bold))
    }
}

private val TIERS = listOf(null, Rarity.Silver, Rarity.Gold, Rarity.Prismatic)
private val TIER_ICONS = mapOf("all" to "view-grid-outline", "silver" to "hexagon-outline", "gold" to "hexagon-slice-6", "prismatic" to "hexagon-multiple")
private val DOT = 4.dp

/**
 * 티어 세로 레일 — 아이템 필터바([ItemFilterBarWidth])와 같은 44. 헤더 토글로 맞바뀌는 두 레일이다.
 * 아이콘은 레일 전용(육각형 채움 정도로 등급이 올라간다). `RarityColors.glyph`는 폴백이라 뜻이 달라 쓰지 않는다.
 * ponytail: RN hitSlop 8은 옮기지 않았다(레일 폭 44 안에서 칸 사이 12만 빈다). 탭이 빗나간다는 말이 나오면 칸을 키운다.
 */
@Composable
private fun TierRail(tier: Rarity?, label: (String) -> String, onChange: (Rarity?) -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.width(ItemFilterBarWidth).fillMaxHeight().padding(top = Spacing.two),
        verticalArrangement = Arrangement.spacedBy(Spacing.double),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TIERS.forEach { key ->
            val active = tier == key
            val name = key?.name?.lowercase() ?: "all"
            // 전체 칩만 테마색 — 나머지는 증강 티어 고유색
            val tint = if (active) key?.let { RarityColors.color(it, p.isDark) } ?: p.text.tertiary else p.text.tertiary
            Column(
                Modifier
                    .fillMaxWidth()
                    .pressable(1f, onClickLabel = label(name)) { onChange(if (active) null else key) }
                    .semantics { selected = active },
                verticalArrangement = Arrangement.spacedBy(Spacing.half),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Mci(TIER_ICONS.getValue(name)), 20.dp, tint = tint)
                Text(label(name), color = tint, style = rnText(9f, 11f, FontWeight.SemiBold))
                Box(Modifier.size(DOT).background(if (active) tint else Color.Transparent, CircleShape))
            }
        }
    }
}
