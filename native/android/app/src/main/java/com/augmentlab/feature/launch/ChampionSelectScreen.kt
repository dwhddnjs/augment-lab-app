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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.augmentlab.ui.design.Text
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
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.surface.GlassCircleButton
import com.augmentlab.ui.surface.iosGlass
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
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
private val ChipIcon = 24.dp
private val ChipPadding = 6.dp
/**
 * iOS 26 시트 안 치수(시트 윗변 기준, iPhone 17 Pro 3x 캡처 2026-12-05):
 * 유리 원 X·✓ 위 16 · 좌우 16 · 지름 44, 큰 제목 28 글리프 83.3, 역할 칩 130, 그리드 182.
 * 검색은 아래에 떠 있는 유리 캡슐 — 좌우·아래 28, 높이 48, 돋보기 20 안쪽, 글자 47 안쪽.
 */
private val HeaderTop = Spacing.three
private val TitleTop = 19.3.dp
private val TitleBottom = 8.7.dp
private val SearchSide = 28.dp
private val SearchHeight = 48.dp
private val SearchIconStart = 20.dp
private val SearchTextStart = 47.dp
private val ClearIcon = 18.dp
private const val SEARCH_TEXT = 17f
private const val SEARCH_LINE = 22f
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

    // 키보드가 오르면 검색 캡슐도 키보드 위 8로 따라 오른다(iOS 툴바 검색)
    val ime = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val searchBottom = if (ime > 0.dp) ime + Spacing.two else SearchSide
    Box(Modifier.fillMaxSize().background(p.surface.base)) {
      Column(Modifier.fillMaxSize()) {
        // 헤더: 유리 원 X · ✓
        Row(Modifier.fillMaxWidth().padding(start = Spacing.three, end = Spacing.three, top = HeaderTop)) {
            GlassCircleButton({ router.back() }, t("cancel")) { GlyphIcon(Glyph.Xmark, p.text.secondary) }
            Spacer(Modifier.weight(1f))
            GlassCircleButton(::start, t("start"), Modifier.alpha(if (selectedId != null) 1f else DISABLED_ALPHA), enabled = selectedId != null) {
                GlyphIcon(Glyph.Check, if (selectedId != null) p.accent.default else p.text.disabled)
            }
        }
        Text(
            t("title"), Modifier.padding(start = Spacing.three, end = Spacing.three, top = TitleTop, bottom = TitleBottom), color = p.text.primary,
            style = rnText(LARGE_TITLE_SIZE, LARGE_TITLE_LINE, FontWeight.Bold),
        )

        LazyVerticalGrid(
            GridCells.Fixed(4),
            Modifier.fillMaxSize(),
            state = grid,
            contentPadding = PaddingValues(start = SideInset, end = SideInset, bottom = searchBottom + SearchHeight + Spacing.three),
            verticalArrangement = Arrangement.spacedBy(Spacing.two),
        ) {
            // 역할 칩 — 리스트 헤더로 함께 스크롤된다(고정 안 함)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.padding(vertical = Spacing.two), horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
                    TagChip(selectedTag == null, t("all"), onClick = { selectedTag = null }) { tint ->
                        GlyphIcon(Glyph.Grid, tint)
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
      SearchBar(
          query, { query = it }, t("searchPlaceholder"), t("clear"),
          Modifier.align(Alignment.BottomCenter).padding(start = SearchSide, end = SearchSide, bottom = searchBottom),
      )
    }
}

/** iOS 26 툴바 검색(`.searchable(placement: .toolbar)`) — 아래에 떠 있는 유리 캡슐. 글자가 있으면 지우기 버튼. */
@Composable
private fun SearchBar(value: String, onChange: (String) -> Unit, placeholder: String, clearLabel: String, modifier: Modifier) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    val style = rnText(SEARCH_TEXT, SEARCH_LINE, FontWeight.Normal).copy(color = p.ios.label)
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().height(SearchHeight).iosGlass(CircleShape, p.ios.searchFill),
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(p.accent.default),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { field ->
            Box(Modifier.fillMaxSize()) {
                GlyphIcon(Glyph.Search, p.ios.searchPlaceholder, Modifier.align(Alignment.CenterStart).padding(start = SearchIconStart))
                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(start = SearchTextStart, end = SearchTextStart)) {
                    if (value.isEmpty()) Text(placeholder, color = p.ios.searchPlaceholder, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
                if (value.isNotEmpty()) Box(
                    Modifier.align(Alignment.CenterEnd).padding(end = Spacing.double)
                        .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { onChange("") }
                        .semantics { contentDescription = clearLabel },
                ) { Icon(Mci("close-circle"), ClearIcon, tint = p.ios.searchPlaceholder) }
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
