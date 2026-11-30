package com.augmentlab.feature.custom.pick

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.custom.CustomDraft
import com.augmentlab.core.data.Item
import com.augmentlab.core.items.ItemFilter
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.items.ItemFilterBar
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable

private val L = L10n(ko = mapOf("empty" to "결과 없음"), en = mapOf("empty" to "No results"))

private const val COLUMNS = 8
private val PAD = Spacing.two
private val GAP = Spacing.one
private val MIN_CELL = 36.dp

/**
 * 커스텀 화면 왼쪽(6.5)의 아이템 판 — 헤더 토글이 증강 그리드와 맞바꾼다 (RN `item-pick-grid.tsx`).
 * 필터 레일은 아이템 선택 화면의 [ItemFilterBar] 그대로(폭 44 = 증강 티어 레일).
 * 칸 크기는 그리드 실측 폭에서 낸다. 아이콘 소스가 64px라 8열(≈50dp)이면 업스케일이 없다 — 열을 줄이면 흐려진다.
 *
 * @param bottomInset 내비게이션 바 높이. 그리드가 화면 끝까지 흐르므로 여기서 띄운다.
 */
@Composable
fun ItemPickGrid(draft: MutableState<CustomDraft>, drag: PickDrag, bottomInset: Dp, modifier: Modifier = Modifier) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val d = draft.value
    val list = d.itemList(data)
    val picked = d.itemIds
    val all = ItemFilter.all[0]

    Row(modifier) {
        // 드래프트는 "전체"를 필터 값으로 들고, 필터바는 null로 쓴다
        ItemFilterBar(if (d.itemFilter.id == all.id) null else d.itemFilter, { draft.value = draft.value.copy(itemFilter = it ?: all) })

        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().border(hairline(), p.border.subtle).clipToBounds()) {
            // 내리지 않는다 — 버린 소수가 8열만큼 쌓여 오른쪽 여백만 넓어진다.
            val size = max(MIN_CELL, (maxWidth - PAD * 2 - GAP * (COLUMNS - 1)) / COLUMNS)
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
                    items(list, key = { it.id }) { ItemCell(it, size, it.id in picked, d.quickMode, drag) }
                }
            }
        }
    }
}

@Composable
private fun ItemCell(item: Item, size: Dp, picked: Boolean, quickMode: Boolean, drag: PickDrag) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val shape = Radius.shape(Radius.sm)
    val payload = DragPayload.ItemPayload(item)
    Box(
        Modifier
            .then(if (quickMode) Modifier.pressable(PressedOpacity.TILE) { drag.commit(payload) } else Modifier)
            .dragCell(payload, enabled = !quickMode && !picked, drag = drag)
            .size(size)
            .clip(shape)
            .background(if (picked) p.accent.subtle else p.surface.raised)
            .border(if (picked) 2.dp else 1.dp, if (picked) p.accent.default else p.border.subtle, shape),
        contentAlignment = Alignment.Center,
    ) {
        RemoteImage(data.cdn.itemImageUrl(item.imageKey), Modifier.clip(shape), size = size - 4.dp, contentScale = ContentScale.Fit)
        if (picked) CheckBadge(12.dp, 8f, 12f, Modifier.align(Alignment.TopEnd).padding(1.dp))
    }
}
