package com.augmentlab.feature.launch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.augmentlab.app.shell.AramParams
import com.augmentlab.app.shell.Draft
import com.augmentlab.app.shell.LaunchMode
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.data.CHAMPION_TAGS
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.championTagLabel
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.text.matchName
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.IconRef
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import java.text.Collator
import java.util.Locale

// RN `features/champions/**`(champion-select-screen·use-champion-select·champion-select-grid). spec launch.md §2.

private val L = L10n(
    ko = mapOf("title" to "챔피언 선택", "searchPlaceholder" to "챔피언 검색 (초성 가능)", "start" to "시작하기", "cancel" to "취소", "all" to "전체", "clear" to "지우기"),
    en = mapOf("title" to "Select Champion", "searchPlaceholder" to "Search champions", "start" to "Start", "cancel" to "Cancel", "all" to "All", "clear" to "Clear"),
)

/** RN `ModalLargeTitleStyle` — 티어리스트 챔피언 모달(A-31)도 28이다. 두 곳이 쓰게 되면 공용으로 올린다. */
private const val LARGE_TITLE_SIZE = 28f
private const val LARGE_TITLE_LINE = 34f
private val HeaderIcon = 22.dp
private val HeaderHeight = 44.dp
private val ChipIcon = 24.dp
private val ChipPadding = 6.dp
private val SearchHeight = 36.dp
private val SearchIcon = 18.dp
private val CellBorder = 1.5.dp
private val CellBorderSelected = 2.5.dp
/** 그리드·칩 좌우 여백 */
private val SideInset = Spacing.three + Spacing.one
private const val DISABLED_ALPHA = 0.4f

/** 셸이 전체 높이 시트 안에 그린다. ✓ → 시트 위에 가로 드래프트(시트는 드래프트가 닫힐 때 함께 닫힌다 — CloseDraft). */
@Composable
fun ChampionSelectScreen(mode: LaunchMode, headliner: HeadlinerId?) {
    val router = LocalRouter.current
    val data = LocalGameData.current
    val locale = LocalAppSettings.current.locale
    val p = LocalPalette.current
    val t = L.t()
    val context = LocalContext.current
    val focus = LocalFocusManager.current

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    // 드래프트가 뜨는 동안 ✓가 계속 눌린다 — 가드가 없으면 드래프트가 겹쳐 뜬다.
    var starting by remember { mutableStateOf(false) }

    val collator = remember(locale) { Collator.getInstance(Locale.forLanguageTag(locale.name)) }
    val list = data.champions
        .filter { (selectedTag == null || selectedTag in it.tags) && matchName(it.name, query) }
        .sortedWith(compareBy(collator::compare) { it.name })

    // 첫 진입 때 챔피언 아이콘·역할 칩을 디스크 캐시에 받아 둔다(첫 설치 때 빈 박스 깜빡임 방지).
    LaunchedEffect(data) {
        val loader = SingletonImageLoader.get(context)
        (data.champions.map { data.cdn.championSquareUrl(it.imageKey) } + CHAMPION_TAGS.mapNotNull(Cdn::championClassIconUrl))
            .forEach { loader.enqueue(ImageRequest.Builder(context).data(it).build()) }
    }

    // 스크롤을 시작하면 검색을 끝내고 키보드를 내린다(검색어는 남는다 — 결과를 스크롤할 수 있게).
    val grid = rememberLazyGridState()
    LaunchedEffect(grid) {
        grid.interactionSource.interactions.collect { if (it is DragInteraction.Start) focus.clearFocus() }
    }

    fun start() {
        val id = selectedId ?: return
        if (starting) return
        starting = true
        router.startDraft(if (mode == LaunchMode.Custom) Draft.Custom(id) else Draft.Aram(AramParams(id, headliner = headliner)))
    }

    Column(Modifier.fillMaxSize().background(p.surface.base)) {
        // 헤더: X · ✓
        Row(
            Modifier.fillMaxWidth().height(HeaderHeight).padding(horizontal = Spacing.three),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderButton(Sf("xmark"), t("cancel"), p.text.secondary) { router.back() }
            Spacer(Modifier.weight(1f))
            HeaderButton(
                Sf("checkmark"), t("start"), if (selectedId != null) p.accent.default else p.text.disabled,
                Modifier.alpha(if (selectedId != null) 1f else DISABLED_ALPHA), enabled = selectedId != null, onClick = ::start,
            )
        }
        Text(
            t("title"), Modifier.padding(horizontal = Spacing.three), color = p.text.primary,
            style = rnText(LARGE_TITLE_SIZE, LARGE_TITLE_LINE, FontWeight.Bold),
        )
        SearchField(query, { query = it }, t("searchPlaceholder"), t("clear"), Modifier.padding(horizontal = Spacing.three, vertical = Spacing.two))

        LazyVerticalGrid(
            GridCells.Fixed(4),
            Modifier.fillMaxSize(),
            state = grid,
            contentPadding = PaddingValues(
                start = SideInset, end = SideInset,
                bottom = Spacing.three + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.two),
        ) {
            // 역할 칩 — 리스트 헤더로 함께 스크롤된다(고정 안 함)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.padding(vertical = Spacing.two), horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
                    TagChip(selectedTag == null, t("all"), onClick = { selectedTag = null }) { tint ->
                        Icon(Sf("square.grid.2x2.fill"), ChipIcon, tint = tint)
                    }
                    CHAMPION_TAGS.forEach { tag ->
                        val active = selectedTag == tag
                        TagChip(active, championTagLabel(tag, locale), onClick = { selectedTag = if (active) null else tag }) { tint ->
                            AsyncImage(
                                Cdn.championClassIconUrl(tag), null, Modifier.size(ChipIcon),
                                contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(tint),
                            )
                        }
                    }
                }
            }
            items(list, key = Champion::id) { c ->
                ChampionCell(c, data.cdn.championSquareUrl(c.imageKey), selected = selectedId == c.id) {
                    selectedId = if (selectedId == c.id) null else c.id
                }
            }
        }
    }
}

@Composable
private fun HeaderButton(
    icon: IconRef, label: String, tint: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier,
    enabled: Boolean = true, onClick: () -> Unit,
) {
    // RN hitSlop 12 → 기본 최소 터치 크기 48dp가 22 아이콘을 비슷하게 넓힌다
    Box(
        modifier
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) { Icon(icon, HeaderIcon, tint = tint) }
}

/** iOS 26 미만 검색창 모양: 둥근 sunken 막대 + 돋보기. 글자가 있으면 지우기 버튼. */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, clearLabel: String, modifier: Modifier) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    val style = rnText(TypeStyle.Body).copy(color = p.text.primary)
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().height(SearchHeight),
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(p.accent.default),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { field ->
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(Radius.md)).background(p.surface.sunken).padding(horizontal = Spacing.two),
                horizontalArrangement = Arrangement.spacedBy(Spacing.one + Spacing.half),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Mci("magnify"), SearchIcon, tint = p.text.tertiary)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, color = p.text.tertiary, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
                if (value.isNotEmpty()) HeaderButton(Mci("close-circle"), clearLabel, p.text.tertiary) { onChange("") }
            }
        },
    )
}

@Composable
private fun TagChip(active: Boolean, label: String, onClick: () -> Unit, icon: @Composable (androidx.compose.ui.graphics.Color) -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .clip(RoundedCornerShape(Radius.md))
            .background(if (active) p.accent.subtle else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = label; selected = active }
            .padding(ChipPadding),
    ) { icon(if (active) p.accent.default else p.text.secondary) }
}

@Composable
private fun ChampionCell(champion: Champion, url: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(Radius.md)
    val border: Dp = if (selected) CellBorderSelected else CellBorder
    // RN Pressable에 눌림 스타일이 없다 — 눌림 효과 없음
    Column(
        Modifier
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(Spacing.one),
        verticalArrangement = Arrangement.spacedBy(Spacing.one),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RemoteImage(
            url,
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).border(border, if (selected) p.accent.default else p.border.default, shape),
        )
        Text(
            champion.name, color = if (selected) p.accent.default else p.text.secondary,
            style = rnText(TypeStyle.Label), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
