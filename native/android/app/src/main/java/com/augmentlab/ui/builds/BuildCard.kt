package com.augmentlab.ui.builds

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.augmentlab.app.shell.LocalBuildStore
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.resolveIds
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.core.storage.BuildHeadliner
import com.augmentlab.core.storage.Builds
import com.augmentlab.core.storage.SavedBuild
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.cards.AugmentTile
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
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.toColor
import com.augmentlab.ui.headliner.HeadlinerAssets
import com.augmentlab.ui.surface.PressedOpacity
import kotlin.math.floor
import kotlin.math.max

private val L = L10n(
    ko = mapOf("unknownChampion" to "알 수 없는 챔피언", "custom" to "커스텀 빌드", "deleteConfirm" to "빌드를 삭제할까요?", "deleteOk" to "삭제", "cancel" to "취소"),
    en = mapOf("unknownChampion" to "Unknown champion", "custom" to "Custom build", "deleteConfirm" to "Delete this build?", "deleteOk" to "Delete", "cancel" to "Cancel"),
)

/** 카드 가로:세로. centered splash(1280×720)를 높이 기준으로 채우면 가운데 챔피언 얼굴~상체가 남는 비율. */
const val BUILD_CARD_ASPECT = 0.7f

private val PAD = Spacing.double
private val AUG_SIZE = 26.dp
private val AUG_GAP = Spacing.one
/** 배지 그림의 긴 변(투명 여백 제외, `logoBoxHeight`). K/DA 워드마크는 높이가 이 절반이라 폭이 약 60. */
private val BADGE_INK = 24.dp
/** 날짜 캡슐 높이. 윗줄 높이도 이 값으로 고정한다. */
private val PILL = 26.dp
/** 배지 상자 왼쪽 끝 — 아래 챔피언 이름(PAD)과 같은 세로선. 그림 왼쪽 끝은 각 배지가 여백만큼 당겨 맞춘다. */
private val BADGE_LEFT = PAD - Spacing.two
/** MCI 글리프는 24 격자 안에 사방 2씩 여백을 둔다. */
private const val MDI_INSET = 2f / 24f
/** RN `LAUNCH_ICONS.custom` — + 메뉴의 커스텀과 같은 아이콘 */
private const val CUSTOM_ICON = "tune-variant"
/** 날짜 캡슐 글자 — caption(12)은 26 캡슐 안에서 커 보여 한 단계 줄였다(11/13/600). */
private const val PILL_TEXT = 11f
private const val PILL_LINE = 13f
/** RN `textShadowRadius: 6` — CG blur라 가우시안 σ는 그 절반 */
private val TEXT_SHADOW_SIGMA = 3.dp

/** hex 알파 2자리("4D") → Color 알파 */
private fun Color.hexAlpha(a: String) = copy(alpha = a.toInt(16) / 255f)

/**
 * Skia 마스크 반경(px)으로 바꾼다 — Compose `dropShadow`·글자 그림자 모두 반경을 BlurMaskFilter/setShadowLayer에 넘기고
 * Skia가 σ = 0.57735·r + 0.5 로 바꾼다. 승격 후보: `ui/cards`의 같은 함수와 함께 `ui/design`으로.
 */
private fun sigmaToMaskRadius(sigmaPx: Float) = max(0f, (sigmaPx - 0.5f) / 0.57735f)

/** 카드 조명색 — 커스텀은 민트, 헤드라이너는 그 색, 둘 다 없으면 없음. 카드 위는 모드 무관 어두운 톤이라 다크 토큰을 쓴다. */
private fun stageColor(build: SavedBuild): Color? =
    if (build.custom) Palette.Dark.accent.default
    else HeadlinerId.of(build.headliner?.id)?.let { HeadlinerColors.getValue(it.id).toColor() }

/**
 * 저장된 빌드 카드 한 장 (RN `builds/components/build-card.tsx`) — 홈 캐러셀·내 빌드 그리드. spec home-builds §2.
 * 챔피언 splash(가운데 정렬판)가 카드를 채우고, 헤드라이너 색은 테두리·글로우에만 묻힌다(그림은 가리지 않는다).
 * 왼쪽 위 배지는 헤드라이너 로고, 커스텀 빌드는 커스텀 아이콘. 둘 다 없는 빌드(헤드라이너 도입 전)는 배지·색 없이.
 * 높이 = [width] / [BUILD_CARD_ASPECT]. 누르는 동안 0.92, 물결 없음. 길게 누르면 [onLongClick](보통 [ConfirmDeleteBuild]).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BuildCard(build: SavedBuild, width: Dp, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val data = LocalGameData.current
    val locale = LocalAppSettings.current.locale
    val t = L.t()
    val density = LocalDensity.current
    val champion = data.championsById[build.championId]
    val augments = resolveIds(build.augmentIds, data.augmentsById)
    val tone = stageColor(build)
    val shape = Radius.shape(Radius.xl)

    // 한 줄에 들어가는 만큼만 그린다. 넘치면(보너스 라운드·전환 증강) 마지막 칸을 +n으로 바꾼다.
    val fit = floor((width - PAD * 2 + AUG_GAP) / (AUG_SIZE + AUG_GAP)).toInt()
    val overflow = augments.size > fit
    val shown = if (overflow) augments.take(fit - 1) else augments

    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // scrim이 옅은 윗줄(칭호)이 밝은 그림 위에 놓여도 읽히게.
    val textShadow = Shadow(HeroOverlay.scrimDark[3], Offset.Zero, sigmaToMaskRadius(with(density) { TEXT_SHADOW_SIGMA.toPx() }))

    Box(
        modifier
            .alpha(if (pressed) PressedOpacity.BUILD_CARD else 1f)
            .combinedClickable(source, indication = null, onClick = onClick, onLongClick = onLongClick)
            .clearAndSetSemantics { contentDescription = champion?.name ?: t("unknownChampion") } // RN accessibilityLabel
            .size(width, width / BUILD_CARD_ASPECT)
            // 글로우 `0 6px 14px -8px C4D` — Compose 그림자는 spread(음수 포함)·offset이 있어 CSS 그대로 그린다.
            .then(
                if (tone == null) Modifier else Modifier.dropShadow(shape) {
                    radius = sigmaToMaskRadius(7.dp.toPx()) // CSS blur 14 → σ 7
                    spread = (-8).dp.toPx()
                    offset = Offset(0f, 6.dp.toPx())
                    color = tone.hexAlpha(StageAlpha.GLOW)
                },
            )
            .clip(shape)
            .background(HeroOverlay.cardBase),
    ) {
        if (champion != null) {
            AsyncImage(Cdn.championCenteredUrl(champion.id), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }

        // 그림은 가리지 않는다 — 글자가 놓이는 아래쪽에만 scrim(모드 무관). 조명색은 테두리·글로우에만.
        val scrim = HeroOverlay.scrimDark
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.52f to scrim[0], 0.7f to scrim[1], 0.85f to scrim[2], 1f to scrim[3])))

        // 배지 자리만 어둡게 — 왼쪽 위 모서리에서 (0.6W, 0.3H) 쪽으로 걷힌다. 테두리보다 먼저 깐다(위에 얹으면 왼쪽 위 테두리 색이 걷힌다).
        if (tone != null) {
            val corner = HeroOverlay.scrimCorner
            Box(
                Modifier.matchParentSize().drawBehind {
                    drawRect(Brush.linearGradient(0f to corner[0], 0.45f to corner[1], 1f to corner[2], start = Offset.Zero, end = Offset(size.width * 0.6f, size.height * 0.3f)))
                },
            )
        }

        // 테두리는 그림·scrim 위에 따로 얹는다.
        Box(
            Modifier.matchParentSize().then(
                if (tone != null) Modifier.border(1.dp, tone.hexAlpha(StageAlpha.EDGE), shape)
                else Modifier.border(hairline(), HeroOverlay.tileBorder, shape),
            ),
        )

        // 높이를 캡슐에 고정한다 — 배지 상자는 로고마다 높이가 달라(bees 30 · K/DA 16) 캡슐보다 큰 배지는 위아래로 고르게 넘친다.
        Row(
            Modifier.padding(start = Spacing.two, top = Spacing.two, end = Spacing.two).fillMaxWidth().height(PILL),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StageBadge(build)
            Box(
                Modifier.height(PILL).widthIn(min = PILL).background(HeroOverlay.tileBg, Radius.shape(Radius.full))
                    .padding(horizontal = Spacing.one + Spacing.half),
                contentAlignment = Alignment.Center,
            ) {
                Text(BuildDate.dayLabel(build.createdAt, locale), style = rnText(PILL_TEXT, PILL_LINE, FontWeight.SemiBold), color = HeroOverlay.textPrimary)
            }
        }

        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(PAD), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
            Column {
                if (champion != null) {
                    Text(
                        champion.title, style = rnText(TypeStyle.Caption).copy(shadow = textShadow),
                        color = HeroOverlay.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    champion?.name ?: t("unknownChampion"),
                    style = rnText(TypeStyle.Heading).copy(fontWeight = FontWeight.ExtraBold, shadow = textShadow),
                    color = HeroOverlay.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (augments.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(AUG_GAP)) {
                    shown.forEach { AugmentTile(it.iconPath, it.rarity, AUG_SIZE) }
                    if (overflow) {
                        Box(
                            Modifier.size(AUG_SIZE).background(HeroOverlay.tileBg, Radius.shape(Radius.md))
                                .border(1.dp, HeroOverlay.tileBorder, Radius.shape(Radius.md)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+${augments.size - shown.size}", style = rnText(TypeStyle.Caption), color = HeroOverlay.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

/** 왼쪽 위 배지 — 헤드라이너 로고 또는 커스텀 아이콘. 없으면 빈 자리만 둬 날짜가 오른쪽에 붙어 있게 한다. */
@Composable
private fun StageBadge(build: SavedBuild) {
    if (build.custom) {
        Icon(Mci(CUSTOM_ICON), BADGE_INK, Modifier.offset(x = BADGE_LEFT - BADGE_INK * MDI_INSET), tint = Palette.Dark.accent.default)
        return
    }
    val id = HeadlinerId.of(build.headliner?.id)
    if (id == null) {
        Spacer(Modifier)
        return
    }
    // 판 위가 늘 어두워서 라이트 모드용 그림(light)·흰 로고 칠하기 없이 원본을 그린다.
    val art = HeadlinerAssets.logo(id)
    val height = HeadlinerAssets.logoBoxHeight(id, BADGE_INK)
    val inkLeft = HeadlinerAssets.logoInkLeft(LocalContext.current.resources, id, height)
    Image(
        painterResource(art.small ?: art.res), null,
        Modifier.offset(x = BADGE_LEFT - inkLeft).requiredSize(height * art.aspect, height),
        contentScale = ContentScale.Fit,
    )
}

/**
 * 빌드 삭제 확인 (RN `useConfirmDelete`) — 홈 캐러셀·내 빌드 그리드가 길게 누르기에 붙인다. [build]가 있을 때만 뜬다.
 * 목록은 스토어가 바로 갱신한다. 저장 실패는 조용히 넘긴다(RN `.catch(() => {})`).
 *
 *     var deleting by remember { mutableStateOf<SavedBuild?>(null) }
 *     BuildCard(build, w, onClick = { … }, onLongClick = { deleting = build })
 *     ConfirmDeleteBuild(deleting) { deleting = null }
 */
@Composable
fun ConfirmDeleteBuild(build: SavedBuild?, onDismiss: () -> Unit) {
    if (build == null) return
    val store = LocalBuildStore.current
    val p = LocalPalette.current
    val t = L.t()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("deleteConfirm")) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("cancel"), color = p.text.primary) } },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                runCatching { store.remove(build.id) }
            }) { Text(t("deleteOk"), color = p.status.danger) }
        },
        containerColor = p.surface.raised,
    )
}

@Preview(name = "빌드 카드", widthDp = 720, heightDp = 300)
@Composable
private fun BuildCardPreview() {
    val assets = LocalContext.current.assets
    val data = GameData(AppLocale.ko) { f -> assets.open("data/$f").bufferedReader().use { it.readText() } }
    val now = System.currentTimeMillis()
    val day = 24 * 60 * 60 * 1000L
    val augs = data.augmentPool.take(8).map { it.id }
    val champs = data.champions
    val builds = listOf(
        SavedBuild("1", championId = champs[0].id, augmentIds = augs, itemIds = emptyList(), headliner = BuildHeadliner("kda"), createdAt = Builds.isoString(now)),
        SavedBuild("2", championId = champs[1].id, augmentIds = augs.take(3), itemIds = emptyList(), custom = true, createdAt = Builds.isoString(now - day)),
        SavedBuild("3", championId = champs[2].id, augmentIds = augs.take(4), itemIds = emptyList(), headliner = BuildHeadliner("bees"), createdAt = "2025-11-18T03:00:00.000Z"),
        SavedBuild("4", championId = champs[3].id, augmentIds = augs.take(2), itemIds = emptyList(), createdAt = Builds.isoString(now - 9 * day)),
    )
    ProvideAppSettings(AppSettings(MemoryKeyValueStore())) {
        CompositionLocalProvider(LocalGameData provides data) {
            Row(
                Modifier.background(LocalPalette.current.surface.base).horizontalScroll(rememberScrollState()).padding(Spacing.three),
                horizontalArrangement = Arrangement.spacedBy(Spacing.double),
            ) {
                builds.forEach { BuildCard(it, 160.dp, onClick = {}, onLongClick = {}) }
            }
        }
    }
}
