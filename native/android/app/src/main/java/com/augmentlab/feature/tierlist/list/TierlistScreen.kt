package com.augmentlab.feature.tierlist.list

import androidx.compose.foundation.layout.offset
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Glyph
import androidx.compose.ui.text.font.FontWeight
import com.augmentlab.app.shell.LocalTabBarInset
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.TierRow
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.text.matchName
import com.augmentlab.core.tierlist.Tierlist
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.common.TierMark
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TierColors
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.app.shell.LocalHeaderInset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent

// RN `features/tierlist/screens/tierlist-screen.tsx`·`components/tierlist-champion-cell.tsx`. spec tierlist.md §1.

private val L = L10n(
    ko = mapOf(
        "searchPlaceholder" to "챔피언 검색 (초성 가능)",
        "empty" to "검색 결과가 없습니다",
        "clear" to "지우기",
        "pickShort" to "픽",
        "source" to "aram.gg 집계 · 패치 {patch} · {date} 기준\n티어는 aram.gg 자체 등급(승률·픽률 종합)을 그대로 씁니다. 챔피언 승률·픽률은 칼바람 광란(아수라장) 기준 중국(텐센트) 서버 통계, 증강 승률은 이용자 클라이언트가 업로드한 표본입니다. 아이템은 일반 칼바람(ARAM) 통계입니다. 표본 편향이 있을 수 있습니다.",
    ),
    en = mapOf(
        "searchPlaceholder" to "Search champions",
        "empty" to "No champions found",
        "clear" to "Clear",
        "pickShort" to "Pick",
        "source" to "Data by aram.gg · Patch {patch} · as of {date}\nTiers are aram.gg's own grades (win rate + pick rate combined). Champion win/pick rates are from ARAM Mayhem on CN (Tencent) servers; augment win rates come from user-uploaded samples. Item stats are from standard ARAM. Sampling bias may apply.",
    ),
)

/** 격자·배너 공통 좌우 인셋 */
private val Inset = Spacing.three
/** 셀 아이콘 한 변 — 이름·승률 두 줄과 높이를 맞춘다 */
private val ChampionIcon = 46.dp
private val IconBorder = 1.5.dp
/** iOS 26 내비 바 검색창: 높이 44 캡슐 · 돋보기 왼쪽 14 · 글자 시작 40.3 (2026-12-05 3x 캡처) */
private val SearchHeight = 44.dp
private val SearchIconStart = 14.dp
private val SearchTextStart = 39.1.dp
/** iOS 돋보기는 가운데보다 0.5 위 */
private val SearchIconLift = 0.5.dp
private val ClearIcon = 18.dp
private const val SEARCH_TEXT = 17f
private const val SEARCH_LINE = 22f
/** 검색 줄 = 위 1.1 + 검색창 44 + 아래 15 — 펼치면 S 배너가 iOS처럼 60.1 내려간다 */
private val SearchTop = 1.1.dp
private val SearchBottom = 15.dp

/** 티어리스트 탭 본문. 큰 제목 "티어리스트"·접힘은 셸이 단다. 앱은 티어를 계산하지 않는다(aram.gg 그대로). */
@Composable
fun TierlistScreen() {
    val router = LocalRouter.current
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val focus = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }

    // 검색은 보여줄 챔피언만 고른다 — 티어 배정은 그대로, 결과 없는 섹션은 빠진다.
    val sections = Tierlist.sections(data.tierlist.aram) { row -> data.championsByKey[row.key]?.let { matchName(it.name, query) } == true }

    // 검색창은 첫 줄 — 처음엔 그 아래에서 시작해 숨겨 두고 끌어내리면 보인다(RN hideWhenScrolling, I-41-02).
    val list = rememberLazyListState(initialFirstVisibleItemIndex = 1)
    // 스크롤을 시작하면 키보드를 내린다(검색어는 남는다 — 결과를 스크롤할 수 있게)
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect { if (it is DragInteraction.Start) focus.clearFocus() }
    }

    LazyColumn(Modifier.fillMaxSize().background(p.surface.base), state = list, contentPadding = PaddingValues(top = LocalHeaderInset.current, bottom = LocalTabBarInset.current + Spacing.five)) {
        item("search") {
            SearchField(
                query, { query = it }, t("searchPlaceholder"), t("clear"),
                // 검색창은 내비 바 서랍 — 숨었을 때 헤더 밑(본문 위 여백)으로 비치지 않게 여백 선 아래만 그린다
                Modifier.drawWithContent {
                    val hidden = -(list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }?.offset ?: 0)
                    clipRect(top = hidden.coerceAtLeast(0).toFloat()) { this@drawWithContent.drawContent() }
                }.padding(start = Inset, end = Inset, top = SearchTop, bottom = SearchBottom),
            )
        }
        sections.forEach { section ->
            item("banner-${section.tier}") {
                TierMark(
                    section.tier, TypeStyle.Heading, CircleShape,
                    Modifier.padding(start = Inset, end = Inset, top = Spacing.three, bottom = Spacing.two)
                        .fillMaxWidth().height(Spacing.five).background(p.surface.raised, CircleShape),
                )
            }
            section.rows.forEach { row ->
                item(row.first().key) {
                    Row(
                        Modifier.padding(start = Inset, end = Inset, bottom = Spacing.two),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.two),
                    ) {
                        // 앱 데이터에 없는 챔피언은 빈칸 없이 건너뛴다(RN과 같다)
                        row.forEach { entry -> data.championsByKey[entry.key]?.let { ChampionCell(it, entry, t("pickShort"), Modifier.weight(1f)) } }
                        // 덜 찬 마지막 행의 빈 칸 — 없으면 마지막 카드가 폭 전체로 늘어난다
                        repeat(Tierlist.COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (sections.isEmpty()) item("empty") {
            Text(
                t("empty"), Modifier.fillMaxWidth().padding(top = Spacing.five), color = p.text.tertiary,
                style = rnText(TypeStyle.Body), textAlign = TextAlign.Center,
            )
        }
        item("source") {
            // 마지막 행 아래 8과 합쳐 16 — 티어 구간 사이(배너 위 여백)와 같은 간격
            Text(
                Tierlist.formatSource(t("source"), data.tierlist), Modifier.padding(start = Inset, end = Inset, top = Spacing.two),
                color = p.text.tertiary, style = rnText(TypeStyle.Caption),
            )
        }
    }
}

/** 격자 한 칸 — 아이콘(테두리는 등급색) + 이름 + 승률·픽률. 누르면 상세 모달. RN Pressable에 눌림 스타일 없음. */
@Composable
private fun ChampionCell(champion: Champion, row: TierRow, pickShort: String, modifier: Modifier) {
    val router = LocalRouter.current
    val data = LocalGameData.current
    val p = LocalPalette.current
    val iconShape = RoundedCornerShape(Radius.md)
    Row(
        modifier
            .clip(RoundedCornerShape(Radius.lg))
            .background(p.surface.raised)
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { router.presentTierlistChampion(row.key) }
            .padding(Spacing.two),
        horizontalArrangement = Arrangement.spacedBy(Spacing.two),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RemoteImage(
            data.cdn.championSquareUrl(champion.imageKey),
            Modifier.clip(iconShape).border(IconBorder, TierColors.color(row.tier, p.isDark), iconShape),
            size = ChampionIcon,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
            Text(champion.name, color = p.text.primary, style = rnText(TypeStyle.Label), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = p.accent.default)) { append(Tierlist.pct(row.score)) }
                    append(" · $pickShort ${Tierlist.pct(row.sub)}")
                },
                color = p.text.tertiary, style = rnText(TypeStyle.Caption), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** iOS 26 내비 바 검색창(UISearchController): 회색 캡슐 + 돋보기, 글자가 있으면 지우기. */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, clearLabel: String, modifier: Modifier) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    val style = rnText(SEARCH_TEXT, SEARCH_LINE, FontWeight.Normal).copy(color = p.ios.label)
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().height(SearchHeight).background(p.ios.navSearchFill, CircleShape),
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(p.accent.default),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { field ->
            Box(Modifier.fillMaxSize()) {
                GlyphIcon(Glyph.Search, p.ios.navSearchPlaceholder, Modifier.align(Alignment.CenterStart).padding(start = SearchIconStart).offset(y = -SearchIconLift))
                Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(start = SearchTextStart, end = SearchTextStart)) {
                    if (value.isEmpty()) Text(placeholder, color = p.ios.navSearchPlaceholder, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
                if (value.isNotEmpty()) Box(
                    Modifier.align(Alignment.CenterEnd).padding(end = SearchIconStart)
                        .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { onChange("") }
                        .semantics { contentDescription = clearLabel },
                ) { Icon(Mci("close-circle"), ClearIcon, tint = p.ios.navSearchPlaceholder) }
            }
        },
    )
}
