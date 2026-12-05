package com.augmentlab.feature.builddetail

import androidx.compose.foundation.layout.offset
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Glyph
import androidx.compose.ui.semantics.role
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.round
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.augmentlab.ui.common.IosAlert
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import coil3.compose.AsyncImage
import com.augmentlab.app.shell.LocalBuildStore
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.Item
import com.augmentlab.core.data.championTagLabel
import com.augmentlab.core.data.resolveIds
import com.augmentlab.core.items.formatItemStats
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.core.text.cleanAugmentDescription
import com.augmentlab.core.text.cleanItemDescription
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.SharedPreferencesStore
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.cards.AugmentTile
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.headliner.DetailCardRow
import com.augmentlab.ui.headliner.HeadlinerSummary
import com.augmentlab.ui.items.ItemStatPanel
import com.augmentlab.ui.surface.GlassSurface
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable
import com.google.android.play.core.review.ReviewManagerFactory
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// RN `features/builds/screens/build-detail-screen.tsx` + components(champion-header·augment-list·item-row) + `lib/review.ts`.
// spec home-builds.md §4, design-system §3.8, storage.md §6. 셸은 헤더를 그리지 않는다 — 투명 헤더·휴지통·제목 페이드·인셋은 여기 몫.

private val L = L10n(
    ko = mapOf(
        "augments" to "증강", "items" to "아이템", "stats" to "합산 스탯", "delete" to "빌드 삭제",
        "deleteConfirm" to "빌드를 삭제할까요?", "deleteOk" to "삭제", "cancel" to "취소",
        "notFound" to "빌드를 찾을 수 없어요", "back" to "뒤로",
    ),
    en = mapOf(
        "augments" to "Augments", "items" to "Items", "stats" to "Total Stats", "delete" to "Delete Build",
        "deleteConfirm" to "Delete this build?", "deleteOk" to "Delete", "cancel" to "Cancel",
        "notFound" to "Build not found", "back" to "Back",
    ),
)

/** 배너가 가장 클 때 높이. 스크롤하면 0까지 줄어든다. */
private const val BANNER = 300f
/** 본문 시트가 배너 아래를 덮으며 올라오는 겹침 */
private const val SHEET_OVERLAP = 24f
/** 배너 높이가 0이 되는 스크롤 거리(시트가 화면 위에 닿는 지점) */
private const val COLLAPSE = BANNER - SHEET_OVERLAP
/** 당겨서 이미지를 더 키울 수 있는 여유 */
private const val PULL_EXTRA = 140f
/** 저장하고 들어온 뒤 리뷰 요청까지 — 회전이 끝나고 결과를 본 뒤에 */
private const val REVIEW_DELAY_MS = 1000L
private const val REVIEW_KEY = "review:requested"
private const val REVIEW_MIN_BUILDS = 2
/** 배너 그라데이션 — `surface.base` 알파·위치 (design-system §3.8) */
private val BannerFade = listOf(0f to 0x00, 0.5f to 0x00, 0.68f to 0x14, 0.82f to 0x40, 0.93f to 0xA6, 1f to 0xFF)
/** iOS 내비 바: 상태바 바로 아래 44 줄 — 뒤로 44 원 · 삭제 54×44 알약(유리) */
private val AppBarHeight = 44.dp
private val TrashIcon = 22.dp
private val BackButton = 44.dp
private val TrashButton = 54.dp
/** 유리 속 배너: 흐림 6 · 채도 1.4배 (iOS 26 유리가 뒤 색을 짙게 비친다) */
private val GlassBlur = 6.dp
private const val GLASS_SATURATION = 1.4f
private val GlassRimWidth = 0.75.dp
private val TitleGap = 12.7.dp
/** iOS 뒤로 chevron은 원 가운데보다 1.6 왼쪽에 앉는다(꺾인 끝이 무게 중심) */
private val BackChevronNudge = 1.6.dp
/** 헤더 가장자리 효과: 위에서 아래로 바탕색 불투명도 — 막대 아래 [EdgeFadeExtra]까지 */
private val EdgeFade = listOf(0f to 1f, 0.55f to 0.9f, 1f to 0f)
private val EdgeFadeExtra = 16.dp
private val ChampIcon = 64.dp
private val AugIcon = 56.dp
private val ItemIcon = 40.dp
private val NotFoundIcon = 56.dp
private const val HEADER_TITLE = 17f
private const val HEADER_LINE = 28f

@Composable
fun BuildDetailScreen(id: String, saved: Boolean) {
    val router = LocalRouter.current
    val store = LocalBuildStore.current
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    // 처음 한 번 읽어 둔다 — 삭제 후 뒤로 가는 동안 "없음"으로 깜빡이지 않게(RN과 같다)
    val build = remember(id) { store.get(id) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // 저장하고 들어왔으면 결과를 본 뒤 리뷰를 청한다(2개째부터, 평생 1회). 화면을 떠나면 타이머도 취소된다.
    if (saved && build != null) LaunchedEffect(Unit) {
        delay(REVIEW_DELAY_MS)
        maybeRequestReview(context, store)
    }

    Box(Modifier.fillMaxSize().background(p.surface.base)) {
        if (build == null) {
            Column(Modifier.align(Alignment.Center), Arrangement.spacedBy(Spacing.two), Alignment.CenterHorizontally) {
                Icon(Mci("cards-outline"), NotFoundIcon, tint = p.text.disabled)
                Text(t("notFound"), color = p.text.secondary, style = rnText(TypeStyle.Body))
            }
            TopBar(title = null, fade = 1f, onBack = { router.back() }, onDelete = null)
            return@Box
        }
        val champion = data.championsById[build.championId]
        val augments = resolveIds(build.augmentIds, data.augmentsById).map { a ->
            if (build.transmutedIds?.contains(a.id) == true) a.copy(transmuted = true) else a
        }
        val items = resolveIds(build.itemIds, data.itemsById)

        val scroll = rememberScrollState()
        val pull = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val density = context.resources.displayMetrics.density
        // 맨 위에서 아래로 당기면 배너가 커진다(RN 음수 contentOffset). 놓으면 돌아온다.
        val pullConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y >= 0 || pull.value <= 0f) return Offset.Zero
                    val take = maxOf(available.y, -pull.value * density)
                    scope.launch { pull.snapTo(pull.value + take / density) }
                    return Offset(0f, take)
                }
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y <= 0 || source != NestedScrollSource.UserInput) return Offset.Zero
                    scope.launch { pull.snapTo((pull.value + available.y / density / 2).coerceAtMost(PULL_EXTRA)) }
                    return Offset(0f, available.y)
                }
                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (pull.value > 0f) pull.animateTo(0f)
                    return Velocity.Zero
                }
            }
        }
        val y = scroll.value / density
        val bannerHeight = if (pull.value > 0f) BANNER + pull.value else (BANNER * (1 - y / COLLAPSE)).coerceIn(0f, BANNER)
        val fade = ((y - COLLAPSE * 0.45f) / (COLLAPSE * 0.8f - COLLAPSE * 0.45f)).coerceIn(0f, 1f)
        LaunchedEffect(scroll.isScrollInProgress) { if (!scroll.isScrollInProgress && pull.value > 0f) pull.animateTo(0f) }

        // 배너(본문 뒤, 높이만 줄어든다)
        var bannerOrigin by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxWidth().height(bannerHeight.dp).clipToBounds().onGloballyPositioned { bannerOrigin = it.positionInRoot() }) {
            if (champion != null) AsyncImage(
                Cdn.championSplashUrl(champion.id), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(*BannerFade.map { (at, a) -> at to p.surface.base.copy(alpha = a / 255f) }.toTypedArray()),
                ),
            )
        }

        Column(Modifier.fillMaxSize().nestedScroll(pullConnection).verticalScroll(scroll)) {
            Spacer(Modifier.height(COLLAPSE.dp)) // 배너가 비치는 자리
            val line = hairline() // iOS 시트 안쪽 여백도 rim 선 두께만큼 더 들인다
            Column(
                Modifier.fillMaxWidth().sheetBackground().padding(start = Spacing.three + line, end = Spacing.three + line, top = Spacing.four + line),
                verticalArrangement = Arrangement.spacedBy(Spacing.five),
            ) {
                if (champion != null) ChampionHeader(champion, formatDate(build.createdAt, LocalAppSettings.current.locale))
                HeadlinerSummary(build.headliner, championId = build.championId)
                AugmentList(augments, t("augments"))
                if (items.isNotEmpty()) ItemRows(items, t("items"))
                if (champion != null) Column(verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
                    Text(t("stats"), color = p.text.secondary, style = rnText(TypeStyle.Label))
                    ItemStatPanel(champion.stats, items.map { it.stats })
                }
            }
            Spacer(Modifier.fillMaxWidth().height(240.dp).background(p.surface.base))
        }

        val backdrop = champion?.let { HeroBackdrop(Cdn.championSplashUrl(it.id), bannerHeight.dp, bannerOrigin) }
        TopBar(champion?.name, fade, onBack = { router.back() }, onDelete = { confirmDelete = true }, backdrop = backdrop)
        // 히어로 위 상태바 글자는 라이트에서도 흰색(I-41-01). 헤더가 다 덮이면 테마 색으로.
        StatusBarIcons(light = fade < 1f || p.isDark)
    }

    if (confirmDelete && build != null) IosAlert(
        t("deleteConfirm"), t("deleteOk"),
        onConfirm = {
            confirmDelete = false
            // 지운 뒤 뒤로 — 목록은 스토어가 바로 갱신한다
            runCatching { store.remove(build.id) }
            router.back()
        },
        cancel = t("cancel"), onCancel = { confirmDelete = false }, destructive = true,
    )
}

/** 유리 버튼 뒤에 비칠 배너 — 주소·지금 높이·화면 위치 */
private class HeroBackdrop(val url: String, val height: Dp, val origin: Offset)

/**
 * 배너 위 iOS 26 유리 버튼. Compose엔 뒤를 흐리는 방법이 없어 배너를 버튼 안에 같은 자리로 한 번 더 그려 흐리고 채도를 올린다
 * (Android 12 미만은 흐림 없이 채도만). 헤더가 덮이면([fade]) 배너는 빠지고 옅은 막·테두리만 남는다.
 */
@Composable
private fun HeroGlassButton(
    shape: Shape, width: Dp, backdrop: HeroBackdrop?, fade: Float, label: String, onClick: () -> Unit, content: @Composable () -> Unit,
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.size(width, BackButton).onGloballyPositioned { origin = it.positionInRoot() }.clip(shape)
            .pressable(PressedOpacity.TILE, onClick = onClick).semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        if (backdrop != null && fade < 1f) {
            val screenWidth = LocalConfiguration.current.screenWidthDp.dp
            AsyncImage(
                backdrop.url, null,
                Modifier
                    .layout { m, _ ->
                        val image = m.measure(Constraints.fixed(screenWidth.roundToPx(), backdrop.height.roundToPx().coerceAtLeast(0)))
                        layout(0, 0) { image.place((backdrop.origin - origin).round()) }
                    }
                    .alpha(1f - fade)
                    .blur(GlassBlur, BlurredEdgeTreatment.Unbounded),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(GLASS_SATURATION) }),
            )
        }
        Box(
            Modifier.matchParentSize().background(HeroOverlay.glassTint)
                .border(GlassRimWidth, Brush.verticalGradient(listOf(HeroOverlay.glassRimTop, HeroOverlay.glassRimBottom)), shape),
        )
        content()
    }
}

/** 투명 헤더: 뒤로 · 가운데 제목 · 휴지통(danger) — 버튼은 배너 위 유리. 배경(GlassSurface)과 제목은 [fade]로 나타난다. */
@Composable
private fun TopBar(title: String?, fade: Float, onBack: () -> Unit, onDelete: (() -> Unit)?, backdrop: HeroBackdrop? = null) {
    val p = LocalPalette.current
    val t = L.t()
    Box(Modifier.fillMaxWidth()) {
        // iOS 26 스크롤 가장자리: 막대·선 없이 본문이 위로 갈수록 바탕색에 묻힌다(막대 아래 16까지 옅어짐)
        val base = p.surface.base
        Box(
            Modifier.fillMaxWidth().alpha(fade)
                .background(Brush.verticalGradient(*EdgeFade.map { (at, a) -> at to base.copy(alpha = a) }.toTypedArray()))
                .windowInsetsPadding(WindowInsets.statusBars).height(AppBarHeight + EdgeFadeExtra),
        )
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(AppBarHeight).padding(horizontal = Spacing.three),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // iOS는 배너 위에선 툴바를 다크로 둔다 — 기호가 흰색, 헤더가 반 넘게 덮이면 테마 색
            HeroGlassButton(CircleShape, BackButton, backdrop, fade, t("back"), onBack) {
                GlyphIcon(Glyph.BackChevron, if (fade < 0.5f) HeroOverlay.textPrimary else p.ios.label, Modifier.offset(x = -BackChevronNudge))
            }
            // iOS 26은 제목을 뒤로 버튼 바로 옆(12.7)에 왼쪽 정렬로 둔다
            Text(
                title.orEmpty(), Modifier.weight(1f).alpha(fade).padding(start = TitleGap, end = Spacing.two), color = p.text.primary,
                style = rnText(HEADER_TITLE, HEADER_LINE, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (onDelete != null) HeroGlassButton(CircleShape, TrashButton, backdrop, fade, t("delete"), onDelete) {
                Icon(Mci("trash-can-outline"), TrashIcon, tint = p.status.danger)
            }
            else Spacer(Modifier.size(TrashButton, BackButton))
        }
    }
}

/** 시트: 위 모서리 24 + 위·좌·우 hairline `border.subtle`(아래 변은 없다 — RN `borderBottomWidth` 없음) */
@Composable
private fun Modifier.sheetBackground(): Modifier {
    val p = LocalPalette.current
    val line = hairline()
    val radius = Radius.xxl
    return clip(RoundedCornerShape(topStart = radius, topEnd = radius)).background(p.surface.base).drawWithContent {
        drawContent()
        val w = line.toPx()
        val r = radius.toPx()
        val h = size.height
        val path = Path().apply {
            moveTo(w / 2, h)
            lineTo(w / 2, r)
            arcTo(Rect(w / 2, w / 2, 2 * r - w / 2, 2 * r - w / 2), 180f, 90f, false)
            lineTo(size.width - r, w / 2)
            arcTo(Rect(size.width - 2 * r + w / 2, w / 2, size.width - w / 2, 2 * r - w / 2), 270f, 90f, false)
            lineTo(size.width - w / 2, h)
        }
        drawPath(path, p.border.subtle, style = Stroke(w))
    }
}

/** 챔피언 아이콘(accent 테두리) · 이름 800 · 칭호 · 역할 칩 · 생성일 */
@Composable
private fun ChampionHeader(champion: Champion, date: String) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val locale = LocalAppSettings.current.locale
    val iconShape = RoundedCornerShape(Radius.md)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.three), verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(data.cdn.championSquareUrl(champion.imageKey), Modifier.clip(iconShape).border(1.5.dp, p.accent.default, iconShape), size = ChampIcon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
            Text(
                champion.name, color = p.text.primary, style = rnText(TypeStyle.Heading).copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(champion.title, color = p.text.tertiary, style = rnText(TypeStyle.Caption), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.one)) {
                champion.tags.forEach { tag ->
                    Text(
                        championTagLabel(tag, locale),
                        Modifier.clip(CircleShape).background(p.accent.subtle).padding(horizontal = Spacing.two, vertical = Spacing.half),
                        color = p.accent.default, style = rnText(TypeStyle.Caption),
                    )
                }
            }
        }
        Text(date, color = p.text.tertiary, style = rnText(TypeStyle.Caption))
    }
}

/** 증강 목록 — 희귀도 카드 행 + 이름(전환이면 "전환: ") + 정리한 설명 */
@Composable
private fun AugmentList(augments: List<Augment>, label: String) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
        Text("$label ${augments.size}", color = p.text.secondary, style = rnText(TypeStyle.Label))
        augments.forEach { a ->
            DetailCardRow(RarityColors.color(a.rarity, p.isDark), data.displayName(a), description = cleanAugmentDescription(a.description)) {
                AugmentTile(a.iconPath, a.rarity, AugIcon, background = HeroOverlay.cardBase)
            }
        }
    }
}

/** 아이템 — 한 그룹 카드 안에 행을 쌓고 사이는 홈(surface.base 1px, 글자 시작부터) */
@Composable
private fun ItemRows(items: List<Item>, label: String) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val locale = LocalAppSettings.current.locale
    val group = RoundedCornerShape(Radius.lg)
    val tile = RoundedCornerShape(Radius.md)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
        Text("$label ${items.size}", color = p.text.secondary, style = rnText(TypeStyle.Label))
        Column(Modifier.fillMaxWidth().clip(group).background(p.surface.raised).border(hairline(), p.border.subtle, group)) {
            items.forEachIndexed { i, item ->
                if (i > 0) Box(
                    Modifier.padding(start = Spacing.three + ItemIcon + Spacing.double, end = Spacing.three)
                        .fillMaxWidth().height(1.dp).background(p.surface.base),
                )
                Row(Modifier.padding(Spacing.three), horizontalArrangement = Arrangement.spacedBy(Spacing.double)) {
                    RemoteImage(
                        data.cdn.itemImageUrl(item.imageKey),
                        Modifier.clip(tile).background(HeroOverlay.cardBase).border(1.dp, p.border.subtle, tile),
                        size = ItemIcon, contentScale = ContentScale.Fit,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                        Text(item.name, color = p.text.primary, style = rnText(TypeStyle.Label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatItemStats(item, locale), color = p.accent.default, style = rnText(TypeStyle.Caption).copy(fontWeight = FontWeight.SemiBold))
                        val effect = cleanItemDescription(item.description)
                        if (effect.isNotEmpty()) Text(effect, Modifier.padding(top = Spacing.half), color = p.text.secondary, style = rnText(TypeStyle.Caption))
                    }
                }
            }
        }
    }
}

/** RN `toLocaleDateString('ko-KR' | 'en-US')` → "2026. 11. 27." / "11/27/2026" (기기 시간대) */
private fun formatDate(iso: String, locale: AppLocale): String = runCatching {
    val pattern = if (locale == AppLocale.ko) "yyyy. M. d." else "M/d/yyyy"
    DateTimeFormatter.ofPattern(pattern).format(Instant.parse(iso).atZone(ZoneId.systemDefault()))
}.getOrDefault("")

@Composable
private fun StatusBarIcons(light: Boolean) {
    val view = LocalView.current
    val dark = LocalPalette.current.isDark
    if (view.isInEditMode) return
    val window = (view.context.findActivity())?.window ?: return
    LaunchedEffect(light) { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !light }
    DisposableEffect(Unit) { onDispose { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark } }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * 리뷰 요청(RN `lib/review.ts`, storage.md §6): 요청한 적 없음 → 빌드 2개 이상 → (기록 먼저) Play In-App Review. 오류는 전부 삼킨다.
 * 실제로 뜰지는 Play가 정한다(할당량·내부 테스트 트랙).
 */
private fun maybeRequestReview(context: Context, store: BuildStore) {
    runCatching {
        val activity = context.findActivity() ?: return
        val prefs = SharedPreferencesStore(context.applicationContext)
        if (prefs.get(REVIEW_KEY) != null) return
        if (store.load().size < REVIEW_MIN_BUILDS) return
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (!task.isSuccessful) return@addOnCompleteListener // 쓸 수 없음 — 다음에 다시 묻는다
            runCatching {
                prefs.set(REVIEW_KEY, "1")
                manager.launchReviewFlow(activity, task.result)
            }
        }
    }
}
