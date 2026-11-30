package com.augmentlab.feature.aram.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.GameData
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.storage.BuildHeadliner
import com.augmentlab.infra.images.AugmentImage
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.RarityColors
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.surfaceBackground
import com.augmentlab.ui.headliner.HeadlinerSummary
import kotlin.math.roundToInt

private val L = L10n(
    ko = mapOf("title" to "내 빌드", "augments" to "증강"),
    en = mapOf("title" to "My Build", "augments" to "Augments"),
)

/** 칼바람 4픽에 보너스(K/DA·열혈 팬)·전환 증강으로 늘어나는 몫까지 3열 두 줄. 전환이 증강을 더 주면 그 이상으로 늘어난다. */
private const val SLOTS = 6
private const val COLUMNS = 3
private val CELL_BORDER = 1.5.dp
/** RN Android·iOS 점선 = 선 두께 × 3 */
private val DASH = CELL_BORDER * 3

/**
 * 칼바람 픽 현황 서랍 내용 (RN `picked-drawer.tsx`). spec/aram.md §3.
 * 챔피언 요약 → 헤드라이너 요약(compact) → 3열 증강 그리드("n/6").
 * 좌우 여백은 대칭이고 오른쪽 안전 영역을 두지 않는다 — 그리드가 서랍 끝까지 찬다.
 *
 * @param width 서랍 실제 폭([SideDrawer]가 넘겨 준다)
 * @param headliner 이번 판 헤드라이너(`HeadlinerProgress.toBuildHeadliner()`)
 */
@Composable
internal fun PickedDrawer(picked: List<Augment>, width: Dp, championId: String? = null, headliner: BuildHeadliner? = null) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val pad = Spacing.three
    val cell = (width - pad * 2 - Spacing.two * (COLUMNS - 1)) / COLUMNS
    val cells = List(maxOf(SLOTS, picked.size)) { picked.getOrNull(it) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(pad),
        verticalArrangement = Arrangement.spacedBy(Spacing.four),
    ) {
        Text(t("title"), style = rnText(TypeStyle.Heading))

        championId?.let(data.championsById::get)?.let { ChampionSummary(it) }

        HeadlinerSummary(headliner, championId = championId, compact = true)

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
            Text("${t("augments")} ${picked.size}/$SLOTS", color = p.text.secondary, style = rnText(TypeStyle.Label))
            cells.chunked(COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalAlignment = Alignment.Top) {
                    row.forEach { AugmentCell(it, cell) }
                }
            }
        }
    }
}

@Composable
private fun AugmentCell(augment: Augment?, size: Dp) {
    val p = LocalPalette.current
    val shape = Radius.shape(Radius.md)
    if (augment == null) {
        val sunken = p.surface.sunken
        val border = p.border.subtle
        Box(
            Modifier.size(size).drawBehind {
                val w = CELL_BORDER.toPx()
                val r = Radius.md.toPx() - w / 2
                drawRoundRect(sunken, cornerRadius = CornerRadius(Radius.md.toPx()))
                drawRoundRect(
                    border,
                    topLeft = Offset(w / 2, w / 2),
                    size = Size(this.size.width - w, this.size.height - w),
                    cornerRadius = CornerRadius(r),
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH.toPx(), DASH.toPx()))),
                )
            },
        )
        return
    }
    val data = LocalGameData.current
    // 증강 아이콘은 어두운 배경 자산이라 모드와 무관하게 어두운 타일에 담고, 테두리·글리프도 다크 팔레트다.
    val tint = RarityColors.color(augment.rarity, dark = true)
    Column(Modifier.width(size), verticalArrangement = Arrangement.spacedBy(Spacing.one), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size).background(HeroOverlay.cardBase, shape).border(CELL_BORDER, tint, shape), contentAlignment = Alignment.Center) {
            key(augment.id) {
                AugmentImage(augment.iconPath, (size.value * 0.78f).roundToInt().dp, tint, Mci(RarityColors.glyph(augment.rarity)))
            }
        }
        // 라이트 모드 등급색은 11pt 글자 대비(4.5:1)에 못 미쳐 이름은 보조색으로 둔다.
        Text(
            data.displayName(augment),
            Modifier.fillMaxWidth(),
            color = if (p.isDark) tint else p.text.secondary,
            style = rnText(11f, 14f, FontWeight.SemiBold),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "서랍 — 열기·스와이프", widthDp = 860, heightDp = 400)
@Composable
private fun PickedDrawerPreview() {
    val assets = LocalContext.current.assets
    val data = GameData(AppLocale.ko) { f -> assets.open("data/$f").bufferedReader().use { it.readText() } }
    var open by remember { mutableStateOf(true) }
    ProvideAppSettings(AppSettings(MemoryKeyValueStore())) {
        CompositionLocalProvider(LocalGameData provides data) {
            SideDrawer(open, { open = it }, panel = { w ->
                PickedDrawer(data.augmentPool.take(4), w, data.champions.firstOrNull()?.id, BuildHeadliner("kda"))
            }) {
                Box(Modifier.fillMaxSize().surfaceBackground(), contentAlignment = Alignment.Center) {
                    Button({ open = true }) { Text("서랍 열기") }
                }
            }
        }
    }
}
