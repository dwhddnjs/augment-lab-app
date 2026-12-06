package com.augmentlab.feature.custom.selected

import androidx.compose.ui.unit.DpSize
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.iosLandscapeSides
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.Item
import com.augmentlab.core.data.championTagLabel
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.text.matchName
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.items.ItemStatPanel
import com.augmentlab.ui.surface.GlassSurface
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable
import java.text.Collator
import java.util.Locale
import kotlin.math.floor

private val L = L10n(
    ko = mapOf("changeTitle" to "챔피언 변경", "search" to "챔피언 검색 (초성 가능)", "empty" to "결과 없음", "statTitle" to "스탯", "close" to "닫기"),
    en = mapOf("changeTitle" to "Change champion", "search" to "Search champions", "empty" to "No results", "statTitle" to "Stats", "close" to "Close"),
)

private const val CHANGE_COLUMNS = 8
private val MIN_CELL = 32.dp
private val SEARCH_HEIGHT = 36.dp
private val STAT_ICON = 38.dp

/**
 * 화면을 나가지 않고 챔피언만 바꾸는 오버레이 (RN `champion-change-overlay.tsx`).
 * 라우트(챔피언 선택 시트)로 띄우지 않는다 — 돌아올 때 커스텀 화면이 다시 만들어지면 담은 것이 사라지고, 가로 잠금 위 시트는 회전이 풀린다.
 * 고르면 `onSelect(id)` → 화면이 `draft.copy(championId = id)`(담은 것은 유지).
 */
@Composable
fun ChampionChangeOverlay(selectedId: String, onSelect: (String) -> Unit, onClose: () -> Unit) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val focus = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    val collator = remember(data.locale) { Collator.getInstance(Locale.forLanguageTag(data.locale.name)) }
    val filtered = data.champions.filter { matchName(it.name, query) }.sortedWith(compareBy(collator::compare) { it.name })

    OverlaySheet(t("changeTitle"), t("close"), widthRatio = 1f, headerGap = Spacing.two, onClose = onClose) {
        val textStyle = rnText(14f, 18f).copy(color = p.text.primary)
        BasicTextField(
            query, { query = it },
            Modifier.fillMaxWidth().height(SEARCH_HEIGHT),
            textStyle = textStyle,
            singleLine = true,
            cursorBrush = SolidColor(p.accent.default),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            decorationBox = { field ->
                val md = Radius.shape(Radius.md)
                Box(
                    Modifier.fillMaxSize().clip(md).background(p.surface.sunken).border(1.dp, p.border.subtle, md).padding(horizontal = Spacing.two),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) Text(t("search"), color = p.text.tertiary, style = textStyle.copy(color = p.text.tertiary), maxLines = 1)
                    field()
                }
            },
        )

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // 하한 32 — 시트가 좁아지면 칸이 음수로 뒤집힌다.
            val gap = Spacing.two
            val cell = max(MIN_CELL, floor(((maxWidth - gap * (CHANGE_COLUMNS - 1)) / CHANGE_COLUMNS).value).dp)
            if (filtered.isEmpty()) {
                Text(t("empty"), Modifier.align(Alignment.Center), color = p.text.tertiary, style = rnText(TypeStyle.Caption))
            } else {
                LazyVerticalGrid(
                    GridCells.FixedSize(cell),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    items(filtered, key = { it.id }) { ChampionCell(it, cell, it.id == selectedId) { onSelect(it.id) } }
                }
            }
        }
    }
}

@Composable
private fun ChampionCell(champion: Champion, size: Dp, selected: Boolean, onClick: () -> Unit) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val md = Radius.shape(Radius.md)
    Column(
        Modifier.width(size).pressable(PressedOpacity.TILE, onClickLabel = champion.name, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.half),
    ) {
        RemoteImage(
            data.cdn.championSquareUrl(champion.imageKey),
            Modifier.clip(md).border(if (selected) 2.5.dp else 1.dp, if (selected) p.accent.default else p.border.subtle, md),
            size = size,
        )
        Text(
            champion.name,
            Modifier.fillMaxWidth(),
            color = if (selected) p.accent.default else p.text.tertiary,
            style = rnText(9f, 11f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 챔피언 정보 + 담은 아이템 합산 스탯 (RN `champion-stat-overlay.tsx`). 표는 빌드 상세·아이템 선택과 같은 [ItemStatPanel].
 * 스탯 표는 한 열이라 넓힐 이유가 없다 — 넓히면 항목명과 값이 양 끝으로 벌어져 눈이 멀리 튄다(폭 42%).
 */
@Composable
fun ChampionStatOverlay(champion: Champion, items: List<Item>, onClose: () -> Unit) {
    val data = LocalGameData.current
    val locale = LocalAppSettings.current.locale
    val p = LocalPalette.current
    val t = L.t()
    val md = Radius.shape(Radius.md)
    val line = p.border.subtle

    OverlaySheet(t("statTitle"), t("close"), widthRatio = 0.42f, headerGap = 0.dp, onClose = onClose) {
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawRect(line, Offset(0f, size.height - 1.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
                .padding(bottom = Spacing.two),
            horizontalArrangement = Arrangement.spacedBy(Spacing.two),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RemoteImage(data.cdn.championSquareUrl(champion.imageKey), Modifier.clip(md).border(1.5.dp, p.accent.default, md), size = STAT_ICON)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(champion.name, style = rnText(TypeStyle.Label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                // 스탯 표의 머리말이라 타이틀·역할을 한 줄로 합쳐 소개가 표보다 커 보이지 않게 한다.
                Text(
                    (listOf(champion.title) + champion.tags.map { championTagLabel(it, locale) }).joinToString(" · "),
                    color = p.text.tertiary, style = rnText(10f, 13f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ItemStatPanel(champion.stats, items.map { it.stats }, Modifier.padding(bottom = Spacing.four), seeThrough = p.ios.sheetTableGlassFill)
        }
    }
}

/**
 * 두 오버레이의 뼈대 — 배경을 누르면 닫히고, 표면 시트를 화면 한가운데 띄운다.
 * 세로 안전 영역은 먹지 않는다. 가로만 노치를 피한다. 키보드도 시트를 밀지 않는다(ime 인셋을 쓰지 않는다).
 *
 * @param widthRatio 시트 폭(여백 뺀 영역 대비). 높이는 90%.
 * @param headerGap 머리와 다음 줄 사이에 더 띄울 간격
 */
@Composable
private fun OverlaySheet(
    title: String,
    closeLabel: String,
    widthRatio: Float,
    headerGap: Dp,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    val xl = Radius.shape(Radius.xl)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(p.surface.overlay)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = closeLabel, onClick = onClose),
        )
        BoxWithConstraints(
            Modifier.fillMaxSize().iosLandscapeSides().padding(Spacing.three),
            contentAlignment = Alignment.Center,
        ) {
            // 화면 위에 떠 있는 표면 — 빈 곳의 탭이 뒤 배경(닫기)으로 새지 않게 막는다.
            GlassSurface(
                Modifier
                    .size(maxWidth * widthRatio, maxHeight * 0.9f)
                    .border(1.dp, p.border.subtle, xl)
                    .pointerInput(Unit) {},
                shape = xl,
                seeThrough = p.ios.sheetGlassFill,
            ) {
                // 아래는 비운다 — 목록이 시트 끝까지 흘러야 스크롤 중 잘린 느낌이 안 난다.
                Column(Modifier.padding(start = Spacing.three, top = Spacing.three, end = Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = headerGap), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, Modifier.weight(1f), style = rnText(TypeStyle.Label))
                        // iOS는 글자 "✕"(잉크 오른쪽 여백 0.7, 줄 높이 20) — 같은 자리에 그린다
                        Box(Modifier.size(SheetCloseBox).pressable(1f, onClickLabel = closeLabel, onClick = onClose), contentAlignment = Alignment.Center) {
                            GlyphIcon(Glyph.SheetClose, p.text.primary)
                        }
                    }
                    content()
                }
            }
        }
    }
}

private val SheetCloseBox = DpSize(11.4.dp, 20.dp)
