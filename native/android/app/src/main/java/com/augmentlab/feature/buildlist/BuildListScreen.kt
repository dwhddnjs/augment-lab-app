package com.augmentlab.feature.buildlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalBuildStore
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.app.shell.StackRoute
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.storage.SavedBuild
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.builds.BuildCard
import com.augmentlab.ui.builds.BuildDate
import com.augmentlab.ui.builds.ConfirmDeleteBuild
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText

// RN `features/builds/screens/build-list-screen.tsx`·`components/build-filter-bar.tsx`. spec home-builds.md §3.
// 큰 제목 "내 빌드"·뒤로·접힘은 셸이 단다.

private val L = L10n(
    ko = mapOf(
        "emptyHint" to "빌드를 완료하면 여기에 쌓여요", "noMatch" to "조건에 맞는 빌드가 없어요",
        "all" to "전체", "week" to "최근 7일", "prismatic" to "프리즘", "custom" to "커스텀",
    ),
    en = mapOf(
        "emptyHint" to "Finish a build to see it here", "noMatch" to "No builds match this filter",
        "all" to "All", "week" to "7 days", "prismatic" to "Prismatic", "custom" to "Custom",
    ),
)

private enum class BuildFilter { all, week, prismatic, custom }

private val GridGap = Spacing.double
/** iOS 기본 세그먼트 높이 */
private val SegmentHeight = 32.dp

@Composable
fun BuildListScreen() {
    val router = LocalRouter.current
    val store = LocalBuildStore.current
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    var filter by rememberSaveable { mutableStateOf(BuildFilter.all) }
    var deleting by remember { mutableStateOf<SavedBuild?>(null) }
    LaunchedEffect(store) { store.load() }

    // null = 로딩 중 — 깜빡이지 않게 빈 상태와 구분한다
    val builds = store.builds
    val all = builds.orEmpty()
    // 조회용 전체 증강(풀이 아니라 — 지금 풀에서 빠진 증강도 프리즘이면 프리즘 빌드다. RN `useAugments`)
    val prismaticIds = data.augments.filter { it.rarity == Rarity.Prismatic }.mapTo(mutableSetOf()) { it.id }
    val shown = all.filter { b ->
        when (filter) {
            BuildFilter.all -> true
            BuildFilter.week -> BuildDate.isWithinWeek(b.createdAt)
            BuildFilter.prismatic -> b.augmentIds.any { it in prismaticIds }
            BuildFilter.custom -> b.custom
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(p.surface.base)) {
        val cardWidth = (maxWidth - Spacing.three * 2 - GridGap) / 2
        LazyVerticalGrid(
            GridCells.Fixed(2),
            Modifier.fillMaxSize(),
            // 탭바는 본문 아래에 따로 놓여 겹치지 않는다 — RN의 BottomTabInset은 필요 없다
            contentPadding = PaddingValues(start = Spacing.three, end = Spacing.three, top = Spacing.two, bottom = Spacing.three),
            horizontalArrangement = Arrangement.spacedBy(GridGap),
            verticalArrangement = Arrangement.spacedBy(GridGap),
        ) {
            if (all.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { FilterBar(filter) { filter = it } }
            items(shown, key = SavedBuild::id) { b ->
                BuildCard(b, cardWidth, onClick = { router.push(StackRoute.Build(b.id)) }, onLongClick = { deleting = b })
            }
            if (builds != null && shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    t(if (all.isEmpty()) "emptyHint" else "noMatch"), Modifier.fillMaxWidth().padding(top = Spacing.four),
                    color = p.text.tertiary, style = rnText(TypeStyle.Caption), textAlign = TextAlign.Center,
                )
            }
        }
    }
    ConfirmDeleteBuild(deleting) { deleting = null }
}

/** 세그먼트 4종(android-mapping §5 → SingleChoiceSegmentedButtonRow). 체크 아이콘 없이 선택 칸만 accent. 높이 32. */
@Composable
private fun FilterBar(value: BuildFilter, onChange: (BuildFilter) -> Unit) {
    val p = LocalPalette.current
    val t = L.t()
    val entries = BuildFilter.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(SegmentHeight)) {
        entries.forEachIndexed { i, f ->
            SegmentedButton(
                selected = value == f,
                onClick = { onChange(f) },
                shape = SegmentedButtonDefaults.itemShape(i, entries.size),
                icon = {},
                border = BorderStroke(hairline(), p.border.default),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = p.accent.default, activeContentColor = p.accent.onAccent,
                    inactiveContainerColor = p.surface.raised, inactiveContentColor = p.text.primary,
                ),
            ) { Text(t(f.name), style = rnText(TypeStyle.Caption), maxLines = 1) }
        }
    }
}
