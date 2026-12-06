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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.Text
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.surface.GlassCircleButton
import com.augmentlab.ui.surface.LocalBackdrop
import com.augmentlab.ui.surface.TOOLBAR_SEARCH_SATURATION
import com.augmentlab.ui.surface.ToolbarSearchBlur
import com.augmentlab.ui.surface.backdropSource
import com.augmentlab.ui.surface.iosGlass
import com.augmentlab.ui.surface.rememberBackdrop
import java.text.Collator
import java.util.Locale
import com.augmentlab.ui.surface.glassSoftShadow
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.derivedStateOf
import com.augmentlab.ui.common.SheetInlineTitle
import com.augmentlab.ui.common.SheetTopEdge
import com.augmentlab.ui.common.rememberHeaderDarkness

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
/**
 * iOS 26 툴바 아래 가장자리 효과(3x 캡처 — 화면 양 끝 세로 단면): 캡슐 위 끝에서 잰 거리(pt) → 덮는 세기.
 * 다크는 바탕색으로 덮고(흐림 없음) 라이트는 검게 누른다. 캡슐 안쪽 값은 유리에 가려 보이지 않는다.
 */
private val EdgeDark = listOf(-4f to 0.25f, 0f to 0.25f, 24f to 0.82f, 58f to 0.82f, 76f to 0.70f)
private val EdgeLight = listOf(
    -40f to 0f, -30f to 0.012f, -22f to 0.023f, -14f to 0.042f, -7f to 0.063f, 0f to 0.082f,
    24f to 0.15f, 48f to 0.222f, 58f to 0.218f, 67f to 0.199f, 74.5f to 0.169f,
)

/** [profile]을 높이 [height]짜리 상자의 그러데이션 단계로 — 첫 거리만큼 캡슐 위에서 시작한다 */
private fun edgeStops(color: Color, profile: List<Pair<Float, Float>>, height: Dp): Array<Pair<Float, Color>> {
    val above = -profile.first().first
    return profile.map { (d, a) -> ((d + above) / height.value).coerceIn(0f, 1f) to color.copy(alpha = a) }.toTypedArray()
}
private val SearchIconStart = 20.dp
private val SearchTextStart = 47.dp
private val ClearIcon = 18.dp
private const val SEARCH_TEXT = 17f
private const val SEARCH_LINE = 22f
private val CellBorder = 1.5.dp
private val CellBorderSelected = 2.5.dp
/** 유리 원 X·✓ 지름 */
private val HeaderButton = 44.dp
/** 그리드·칩 좌우 여백 */
private val SideInset = Spacing.three + Spacing.one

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
    val gridBackdrop = rememberBackdrop()
    // 큰 제목(첫 칸)이 올라간 정도 0…1 — 작은 제목·위 가장자리 효과가 따라 나타난다
    val titleScroll by remember {
        derivedStateOf {
            val first = grid.layoutInfo.visibleItemsInfo.firstOrNull()
            when {
                grid.firstVisibleItemIndex > 0 -> 1f
                first == null || first.size.height == 0 -> 0f
                else -> (grid.firstVisibleItemScrollOffset / first.size.height.toFloat()).coerceIn(0f, 1f)
            }
        }
    }
    Box(Modifier.fillMaxSize().background(p.surface.base)) {
        // 본문은 헤더(유리 원 줄) 밑까지 깔린다 — iOS 26 시트 내비 바는 투명하다
        LazyVerticalGrid(
            GridCells.Fixed(4),
            // 바탕까지 녹화해야 검색 유리 뒤 빈칸이 투명하게 비지 않는다
            Modifier.fillMaxSize().backdropSource(gridBackdrop).background(p.surface.base),
            state = grid,
            contentPadding = PaddingValues(start = SideInset, end = SideInset, top = HeaderTop + HeaderButton, bottom = searchBottom + SearchHeight + Spacing.three),
            verticalArrangement = Arrangement.spacedBy(Spacing.two),
        ) {
            // 큰 제목 — 본문과 함께 올라가 헤더 밑으로 사라지면 작은 제목이 나타난다. 줄 간격 8은 아래 여백에서 뺀다.
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    t("title"), Modifier.offset(x = Spacing.three - SideInset).padding(top = TitleTop, bottom = TitleBottom - Spacing.two),
                    color = p.text.primary, style = rnText(LARGE_TITLE_SIZE, LARGE_TITLE_LINE, FontWeight.Bold),
                )
            }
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
        val darkness = rememberHeaderDarkness(gridBackdrop, HeaderTop, HeaderButton) { grid.firstVisibleItemIndex to grid.firstVisibleItemScrollOffset }
        SheetTopEdge(gridBackdrop, { titleScroll }, { darkness })
        // 헤더: 유리 원 X · ✓, 가운데 작은 제목
        Box(Modifier.fillMaxWidth().padding(start = Spacing.three, end = Spacing.three, top = HeaderTop).height(HeaderButton)) {
          CompositionLocalProvider(LocalBackdrop provides gridBackdrop) {
            GlassCircleButton({ router.back() }, t("cancel"), Modifier.align(Alignment.CenterStart), backdrop = true, overDark = darkness) {
                GlyphIcon(Glyph.Xmark, p.text.secondary)
            }
            SheetInlineTitle(t("title"), { titleScroll }, darkness, Modifier.align(Alignment.Center))
            GlassCircleButton(::start, t("start"), Modifier.align(Alignment.CenterEnd), enabled = selectedId != null, backdrop = true, overDark = darkness) {
                GlyphIcon(Glyph.Check, if (selectedId != null) p.accent.default else p.text.disabled)
            }
          }
        }
      // iOS 26 툴바 아래 가장자리 효과 — 검색 캡슐 둘레부터 바닥까지
      val edge = if (p.isDark) EdgeDark else EdgeLight
      val edgeHeight = searchBottom + SearchHeight + (-edge.first().first).dp
      Box(
          Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(edgeHeight)
              .background(Brush.verticalGradient(*edgeStops(if (p.isDark) p.surface.base else Color.Black, edge, edgeHeight))),
      )
      CompositionLocalProvider(LocalBackdrop provides gridBackdrop) {
          SearchBar(
              query, { query = it }, t("searchPlaceholder"), t("clear"),
              Modifier.align(Alignment.BottomCenter).padding(start = SearchSide, end = SearchSide, bottom = searchBottom),
          )
      }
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
        modifier.fillMaxWidth().height(SearchHeight)
            .glassSoftShadow(CircleShape, p.ios.searchShadowAlpha)
            .iosGlass(
                CircleShape, p.ios.searchFill, backdrop = ToolbarSearchBlur, backdropFill = p.ios.searchBackdropFill,
                saturation = TOOLBAR_SEARCH_SATURATION, shadow = false,
            ),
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
