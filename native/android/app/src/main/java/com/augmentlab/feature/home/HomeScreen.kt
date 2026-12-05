package com.augmentlab.feature.home

import com.augmentlab.ui.design.BottomTabInset
import com.augmentlab.app.shell.LocalTabBarInset
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LaunchMode
import com.augmentlab.app.shell.LocalBuildStore
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.app.shell.StackRoute
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.HeadlinerRules
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.storage.SavedBuild
import com.augmentlab.feature.tierlist.list.TopTierSection
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.builds.BUILD_CARD_ASPECT
import com.augmentlab.ui.builds.BuildCard
import com.augmentlab.ui.builds.ConfirmDeleteBuild
import com.augmentlab.ui.common.MoreLink
import com.augmentlab.ui.design.HeadlinerColors
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Palette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.StageAlpha
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.alpha
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.headliner.HeadlinerAssets
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable
import kotlin.math.hypot
import kotlin.math.roundToInt
import com.augmentlab.app.shell.LocalHeaderInset

// RN `features/builds/screens/home-screen.tsx`·`components/{start-card,empty-build-card}.tsx`. spec home-builds.md §1.
// 큰 제목·접힘은 셸이 단다.

private val L = L10n(
    ko = mapOf(
        "recent" to "최근 빌드", "seeAll" to "전체 보기",
        "title" to "헤드라이너 선택", "pick" to "{name}(으)로 시작",
        "hint" to "빌드를 완료하면\n여기에 쌓여요", "start" to "새 빌드 시작",
    ),
    en = mapOf(
        "recent" to "Recent Builds", "seeAll" to "See All",
        "title" to "Choose a headliner", "pick" to "Start with {name}",
        "hint" to "Finished builds\nshow up here", "start" to "Start a new build",
    ),
)

private val RecentCard = 148.dp
private const val RECENT_COUNT = 8
private val CardPad = Spacing.three + Spacing.half
/** 가장 긴 이름(HEARTSTEEL·귀염둥이 카페)이 그대로 들어가는 폭. 넷째 타일이 카드 끝에 살짝 걸친다. */
private val TileW = 96.dp
private val TileH = 92.dp
private val Logo = 40.dp
private val EmptyIcon = 28.dp
/** RN iOS 점선(RCTBorderDrawing) = 선 두께 × 3 */
private val DashLength = 3.dp

/** 드래프트 이벤트가 있는 헤드라이너 먼저, 설명만 있는 것은 뒤로. 각 묶음 안은 등장 순서다. */
private val Lineup = HeadlinerId.entries.filter { it in HeadlinerRules.draftEventIds } +
    HeadlinerId.entries.filter { it !in HeadlinerRules.draftEventIds }

@Composable
fun HomeScreen() {
    val router = LocalRouter.current
    val store = LocalBuildStore.current
    val p = LocalPalette.current
    val t = L.t()
    var deleting by remember { mutableStateOf<SavedBuild?>(null) }
    LaunchedEffect(store) { store.load() }
    // null = 로딩 중 — 빈 카드가 깜빡이지 않게 숨긴다
    val builds = store.builds
    val recent = builds.orEmpty().take(RECENT_COUNT)

    Column(
        Modifier.fillMaxSize().background(p.surface.base).verticalScroll(rememberScrollState())
            // iOS처럼 떠 있는 탭바 높이(안전 영역) + BottomTabInset + 24
            .padding(start = Spacing.three, end = Spacing.three, top = LocalHeaderInset.current + Spacing.two, bottom = LocalTabBarInset.current + BottomTabInset + Spacing.four),
        verticalArrangement = Arrangement.spacedBy(Spacing.five - Spacing.one),
    ) {
        // 연타하면 챔피언 시트가 두 번 열린다 — 시트가 떠 있는 동안은 열지 않는다(시트는 바로 세워진다)
        StartCard { id -> if (router.sheet == null) router.presentChampionSelect(LaunchMode.Aram, id) }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.double)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(
                    t("recent"), Modifier.alignByBaseline(), color = p.text.primary,
                    style = rnText(TypeStyle.Heading).copy(fontWeight = FontWeight.ExtraBold),
                )
                if (recent.isNotEmpty()) MoreLink(t("seeAll"), Modifier.alignByBaseline()) { router.push(StackRoute.Builds) }
            }
            // 빈 자리도 카드 모양 — 첫 빌드가 그 자리에 들어선다는 게 보이고, 누르면 바로 시작한다
            if (builds != null && recent.isEmpty()) EmptyBuildCard { router.showModeSelect() }
            if (recent.isNotEmpty()) {
                // 화면 끝까지 넘어가게 본문 여백만큼 바깥으로, 카드 아래 조명 그림자가 잘리지 않게 아래도 16 빼 둔다
                Row(
                    Modifier.bleed(Spacing.three, bottom = Spacing.three).horizontalScroll(rememberScrollState())
                        .padding(start = Spacing.three, end = Spacing.three, bottom = Spacing.three),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.double),
                ) {
                    recent.forEach { b ->
                        BuildCard(b, RecentCard, onClick = { router.push(StackRoute.Build(b.id)) }, onLongClick = { deleting = b })
                    }
                }
            }
        }

        TopTierSection()
    }
    ConfirmDeleteBuild(deleting) { deleting = null }
}

/** 홈 맨 위 시작 카드. 헤드라이너 타일을 누르면 그 헤드라이너로 고정해 시작한다. 무작위 시작은 `+` → 칼바람. */
@Composable
private fun StartCard(onStart: (HeadlinerId) -> Unit) {
    val data = LocalGameData.current
    val t = L.t()
    val shape = RoundedCornerShape(Radius.xxl)
    // 카드 윗변 바깥에서 아래로 번지는 조명 — 처음 보이는 헤드라이너 넷의 색
    val lights = Lineup.take(4).map { HeadlinerColors.getValue(it.id) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HeroOverlay.cardBase)
            .drawBehind {
                // CSS radial-gradient(34% 70% at x% -14%, C73 0%, C00 100%) — 원을 세로로 늘려 타원을 만든다
                val rx = size.width * 0.34f
                val ry = size.height * 0.70f
                val cy = -size.height * 0.14f
                lights.forEachIndexed { i, hex ->
                    val cx = size.width * ((i + 0.5f) / lights.size * 100).roundToInt() / 100f
                    val sy = ry / rx
                    scale(1f, sy, Offset(cx, cy)) {
                        // 늘린 뒤 카드 전체를 덮도록 원래 좌표에서 위아래를 되돌려 잡는다
                        val top = cy - cy / sy
                        drawRect(
                            Brush.radialGradient(listOf(hex.alpha(StageAlpha.LIGHT), hex.alpha("00")), Offset(cx, cy), rx),
                            Offset(0f, top), Size(size.width, size.height / sy),
                        )
                    }
                }
            }
            .border(hairline(), HeroOverlay.tileBorder, shape)
            // 제목은 줄 높이 여백만큼 아래에서 시작해 위를 덜어 낸다(카드 윗변↔제목, 타일↔아랫변이 눈으로 같게)
            .padding(start = CardPad, end = CardPad, bottom = CardPad, top = Spacing.double),
        verticalArrangement = Arrangement.spacedBy(Spacing.two),
    ) {
        Text(t("title"), color = HeroOverlay.textPrimary, style = rnText(TypeStyle.Body).copy(fontWeight = FontWeight.ExtraBold))
        // 카드 가장자리까지 넘어가게 카드 여백만큼 바깥으로(둥근 모서리에서 잘린다)
        Row(
            Modifier.bleed(CardPad).horizontalScroll(rememberScrollState()).padding(horizontal = CardPad),
            horizontalArrangement = Arrangement.spacedBy(Spacing.two),
        ) {
            Lineup.forEach { id ->
                val name = data.headlinerTexts.headliners[id.id]?.name.orEmpty()
                Tile(id, name, t("pick").replace("{name}", name)) { onStart(id) }
            }
        }
    }
}

/** 시작 타일 — 로고 + 이름, 안쪽 위에서 그 색이 은은하게 비친다. 눌림 0.7. */
@Composable
private fun Tile(id: HeadlinerId, name: String, a11y: String, onClick: () -> Unit) {
    val hex = HeadlinerColors.getValue(id.id)
    val color = hex.alpha("FF")
    val shape = RoundedCornerShape(Radius.lg)
    val art = HeadlinerAssets.logo(id)
    // 투명 여백을 뺀 그림이 40이 되게 상자를 키운다(빌드 카드·드래프트 헤더와 같은 logoBoxHeight). 가로로 긴 K/DA는 타일 폭에 맞춰 줄인다.
    val logoW = minOf(HeadlinerAssets.logoBoxHeight(id, Logo) * art.aspect, TileW - Spacing.double)
    Column(
        Modifier
            .pressable(PressedOpacity.TILE, onClick = onClick)
            .semantics { contentDescription = a11y }
            .size(TileW, TileH)
            .clip(shape)
            .background(Palette.Dark.glassFill)
            .drawBehind {
                // CSS radial-gradient(circle at 50% 30%, C47 0%, C00 70%) — circle 기본 크기는 farthest-corner
                val c = Offset(size.width / 2, size.height * 0.3f)
                val r = hypot(maxOf(c.x, size.width - c.x), maxOf(c.y, size.height - c.y))
                drawRect(Brush.radialGradient(0f to hex.alpha(StageAlpha.WASH), 0.7f to hex.alpha("00"), center = c, radius = r))
            }
            .border(hairline(), HeroOverlay.tileBorder, shape)
            .padding(horizontal = Spacing.one),
        verticalArrangement = Arrangement.spacedBy(Spacing.two, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 그림 칸 높이 고정 — 납작한 로고(K/DA) 때문에 이름이 옆 타일보다 올라가지 않게. 상자가 칸보다 크면 위아래로 넘친다.
        Box(Modifier.fillMaxWidth().height(Logo), contentAlignment = Alignment.Center) {
            Image(
                painterResource(art.small ?: art.res), null,
                Modifier.requiredSize(logoW, logoW / art.aspect), contentScale = ContentScale.Fit,
            )
        }
        Text(name, color = color, style = rnText(11f, 14f, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 빌드가 없을 때 캐러셀 첫 자리 — 빌드 카드와 같은 크기·모서리, 점선 테두리. 누르면 모드 선택. */
@Composable
private fun EmptyBuildCard(onClick: () -> Unit) {
    val p = LocalPalette.current
    val t = L.t()
    val radius = Radius.xl
    Column(
        Modifier
            .pressable(PressedOpacity.TILE, onClickLabel = t("start"), onClick = onClick)
            .semantics { contentDescription = t("start") }
            .size(RecentCard, RecentCard / BUILD_CARD_ASPECT)
            .clip(RoundedCornerShape(radius))
            .background(p.surface.raised)
            .drawBehind {
                val w = 1.dp.toPx()
                val dash = DashLength.toPx()
                drawRoundRect(
                    p.border.strong, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(radius.toPx()),
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
                )
            }
            .padding(Spacing.three),
        verticalArrangement = Arrangement.spacedBy(Spacing.two, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Mci("plus"), EmptyIcon, tint = p.text.tertiary)
        Text(t("hint"), color = p.text.tertiary, style = rnText(TypeStyle.Caption), textAlign = TextAlign.Center)
    }
}

/** RN 음수 margin: 좌우 [horizontal]만큼 넓게 잡아 왼쪽으로 밀고, 아래 [bottom]만큼 다음 요소와 겹친다. */
private fun Modifier.bleed(horizontal: Dp, bottom: Dp = 0.dp) = layout { measurable, constraints ->
    val extra = if (constraints.hasBoundedWidth) (horizontal * 2).roundToPx() else 0
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(placeable.width - extra, (placeable.height - bottom.roundToPx()).coerceAtLeast(0)) { placeable.place(-extra / 2, 0) }
}
