package com.augmentlab.ui.items

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.items.ItemFilter
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText

// RN `items/components/item-filter-bar.tsx`·`filter-icon.tsx`. spec item-select.md §3.

/** 세로 필터 사이드 탭 너비 — 그리드·트레이 정렬에 공유(RN `SIDE_TAB_WIDTH`) */
val ItemFilterBarWidth = 44.dp
/** 커스텀 화면 증강 티어 레일과 같은 크기 — 헤더 토글로 맞바뀌는 두 레일이라 다르면 전환할 때 눈에 띈다. */
private val FilterIconSize = 20.dp
private val DotSize = 4.dp
private val IconDotGap = 3.dp

/**
 * 세로 아이템 필터 탭 8개(전체·전사·원딜·암살자·마법사·탱커·서포터·신발).
 * [active] null = 전체. 활성 탭이나 "전체"를 다시 누르면 필터가 풀린다(null).
 * RN hitSlop 10 → Compose 기본 최소 터치 크기(48dp)가 비슷하게 넓혀 준다.
 */
@Composable
fun ItemFilterBar(active: ItemFilter?, onChange: (ItemFilter?) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val locale = LocalAppSettings.current.locale
    Column(
        modifier.width(ItemFilterBarWidth).padding(top = Spacing.one).verticalScroll(rememberScrollState())
            .padding(top = Spacing.one, bottom = Spacing.three),
        verticalArrangement = Arrangement.spacedBy(Spacing.double),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ItemFilter.all.forEach { f ->
            val isActive = active == f || (f.id == "all" && active == null)
            val tint = if (isActive) p.accent.default else p.text.tertiary
            Column(
                Modifier
                    .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Tab) {
                        onChange(if (f.id == "all" || isActive) null else f)
                    }
                    .semantics { contentDescription = f.label(locale); selected = isActive },
                verticalArrangement = Arrangement.spacedBy(IconDotGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FilterIcon(f, tint, FilterIconSize)
                Box(Modifier.size(DotSize).background(if (isActive) p.accent.default else Color.Transparent, CircleShape))
            }
        }
    }
}

/** 역할은 CDragon 역할 아이콘을 한 색으로 칠하고(expo-image `tintColor`), 모르는 역할이면 MCI `sword`, 나머지는 MCI 글리프. */
@Composable
fun FilterIcon(filter: ItemFilter, color: Color, size: Dp, modifier: Modifier = Modifier) {
    when (val icon = filter.icon) {
        is ItemFilter.Icon.Mci -> Icon(Mci(icon.name), size, modifier, tint = color)
        is ItemFilter.Icon.ClassTag -> {
            val url = Cdn.championClassIconUrl(icon.tag)
            if (url == null) Icon(Mci("sword"), size, modifier, tint = color)
            else AsyncImage(
                model = url,
                contentDescription = null,
                modifier = modifier.size(size),
                placeholder = ColorPainter(Color.Transparent),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(color),
            )
        }
    }
}

@Preview(name = "필터 바", heightDp = 420)
@Composable
private fun ItemFilterBarPreview() = ProvideAppSettings(AppSettings(MemoryKeyValueStore())) {
    var active by remember { mutableStateOf<ItemFilter?>(null) }
    Row(Modifier.background(LocalPalette.current.surface.base).padding(Spacing.two)) {
        ItemFilterBar(active, { active = it })
        Spacer(Modifier.width(Spacing.three))
        Text(active?.id ?: "all", style = rnText(TypeStyle.Caption), color = LocalPalette.current.text.primary)
    }
}
