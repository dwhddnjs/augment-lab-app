package com.augmentlab.feature.aram.screen

import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import com.augmentlab.ui.design.iosLandscapeSides
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.AramParams
import com.augmentlab.app.shell.ItemSelectParams
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.aram.AramDraft
import com.augmentlab.core.aram.AramPickResult
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.HeadlinerRules
import com.augmentlab.core.settings.L10n
import com.augmentlab.feature.aram.cards.AramCard
import com.augmentlab.feature.aram.cards.CardRow
import com.augmentlab.feature.aram.cards.KdaBadge
import com.augmentlab.feature.aram.cards.SkillCard
import com.augmentlab.feature.aram.cards.StickerLabel
import com.augmentlab.feature.aram.cards.StickerMark
import com.augmentlab.feature.aram.cards.WorldsBadge
import com.augmentlab.feature.aram.cards.rememberCardPickAnim
import com.augmentlab.feature.aram.drawer.PickedDrawer
import com.augmentlab.feature.aram.drawer.SideDrawer
import com.augmentlab.feature.aram.reveal.HeadlinerReveal
import com.augmentlab.infra.images.ImagePrefetch
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.cards.CardLayout
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.headliner.HeadlinerAssets
import com.augmentlab.ui.headliner.HeadlinerLogo
import com.augmentlab.ui.surface.GlassButton
import com.augmentlab.ui.surface.GlassSurface
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val L = L10n(
    ko = mapOf(
        "round" to "라운드", "skillRound" to "스킬 강화", "exit" to "나가기", "picks" to "픽 현황",
        "exitConfirmAram" to "칼바람을 종료할까요?", "exitOk" to "종료", "exitCancel" to "계속",
    ),
    en = mapOf(
        "round" to "Round", "skillRound" to "Empower", "exit" to "Exit", "picks" to "Picks",
        "exitConfirmAram" to "Exit ARAM?", "exitOk" to "Exit", "exitCancel" to "Continue",
    ),
)

/** 헤더 버튼 좌우 여백 — 카드 영역(rowPad 24)보다 넓게 잡아 버튼이 기기 끝에 붙지 않게 한다. */
private val HEADER_PAD = Spacing.five
/**
 * 헤더 로고 — 투명 여백을 뺀 그림의 긴 변이 32가 되게(`logoBoxHeight`). 정사각 로고는 40이면 라운드 pill과 키가 같아 무겁다.
 * 가로로 긴 K/DA는 그림 높이 16(폭 약 75).
 */
private val HEADER_LOGO_INK = 32.dp
/** 헤더 밑에서 카드까지 내리는 거리(화면 높이 대비). 모든 헤드라이너가 같은 자리 — K/DA 마크가 헤더에서 떨어지고 HEARTSTEEL 줄이 넘치지 않는 값. */
private const val CARD_TOP_RATIO = 0.07f

/**
 * 칼바람 드래프트 화면 (RN `aram-screen.tsx`). spec aram.md §1·§3.
 * 상태는 엔진 [AramDraft](A-24), 카드 연출은 `rememberCardPickAnim`(A-25a). 헤드라이너 등장 연출(A-26)이 화면을 덮고,
 * 끝난 뒤에 카드를 그린다 — Flip 등장은 카드가 처음 그려질 때 돈다. 오른쪽 픽 현황 서랍(A-27)은 연출이 끝나야 스와이프로 열린다.
 * 마지막 픽은 아이템 선택을 위에 **쌓는다**(갈아 끼우면 닫는 순간 세로로 돌았다가 다시 가로로 돈다).
 */
@Composable
fun AramScreen(params: AramParams) {
    val router = LocalRouter.current
    val data = LocalGameData.current
    val context = LocalContext.current
    val palette = LocalPalette.current
    val t = L.t()

    // 헤드라이너가 없으면(무작위 시작·+ 메뉴) 엔진이 판마다 무작위로 고른다. 무효한 id는 라우트가 이미 null로 바꿨다.
    val draft = remember { AramDraft(data.augmentPool, params.headliner) }
    // 엔진은 관찰 가능한 상태가 아니라 바꿀 때마다 이 값을 올려 다시 그린다.
    var version by remember { mutableIntStateOf(0) }
    fun <T> mutate(block: () -> T): T = block().also { version++ }
    // 엔진 값은 여기서 한 번 꺼내 쓴다 — 아래 람다들이 같은 `draft`만 잡으면 Compose가 바뀐 줄 모르고 건너뛴다.
    // `version`을 읽어 둬야 바뀔 때 이 함수가 다시 돈다.
    @Suppress("UNUSED_VARIABLE") val readVersion = version
    val progress = draft.progress
    val round = draft.round
    val currentCards = draft.currentCards
    val picked = draft.picked
    val rerolled = draft.rerolled
    val slotStickers = draft.slotStickers
    val hacked = draft.hacked
    val needsSkillPick = draft.needsSkillPick
    val cardCount = draft.cardCount // 펜타킬 스킬 카드도 3장이라 같은 수
    val anim = rememberCardPickAnim(cardCount)
    var drawerOpen by remember { mutableStateOf(false) }
    var introDone by remember { mutableStateOf(false) }

    // K/DA·열혈 팬의 5번째 선택은 라운드가 아니라 4라운드를 마친 뒤의 보너스다.
    val bonusId = progress.id.takeIf { round >= HeadlinerRules.ARAM_ROUNDS && (it == HeadlinerId.Kda || it == HeadlinerId.Worlds) }
    // 열혈 팬의 21레벨 증강은 5라운드로 센다. K/DA 보너스는 4라운드 뒤 덤이라 `4 / 4`에서 멈춘다.
    val totalRounds = if (progress.id == HeadlinerId.Worlds) draft.rounds else HeadlinerRules.ARAM_ROUNDS

    // 카드 크기는 창 전체(시스템 바·노치 포함)의 긴 변·짧은 변으로 잰다(RN `useLandscapeSize`) — 안전 영역을 빼면 ≈4% 작아진다(I-41-06).
    // 회전 전 값인 프레임에도 긴 변을 가로로 보므로 크기가 흔들리지 않는다.
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val screenW = with(density) { maxOf(window.width, window.height).toDp() }
    val screenH = with(density) { minOf(window.width, window.height).toDp() }
    val cardWidth = CardLayout.cardWidth(screenW, screenH, count = cardCount)

    val spells = data.championSpells[params.championId]
    // 현재 카드 아이콘을 데워 엠블럼이 카드와 함께 뜨게 한다. 리롤로 한 장이 바뀌어도 여기서 받는다(받은 장은 캐시라 바로 끝난다).
    LaunchedEffect(currentCards) {
        currentCards.filter { it.iconPath.isNotEmpty() }
            .forEach { launch { ImagePrefetch.prefetch(context, Cdn.augmentImageUrls(it.iconPath)) } }
    }
    // 펜타킬 스킬 아이콘은 첫 설치 프리웜에 없어 카드가 뜨기 전에 받아 둔다.
    LaunchedEffect(progress.id, spells) {
        if (progress.id != HeadlinerId.Pentakill || spells == null) return@LaunchedEffect
        listOf(spells.q, spells.w, spells.e, spells.r).forEach { launch { ImagePrefetch.prefetch(context, listOf(data.cdn.spellImageUrl(it.image))) } }
    }

    // 마지막 라운드를 고르면 아이템 선택으로. 픽 연출이 끝난 뒤 불리고, 도중에 나가면 연출 타이머가 끊겨 불리지 않는다.
    // true면 카드가 고른 모습 그대로 멈춘다(다음 라운드를 돌리지 않는다).
    fun leaveIfDone(result: AramPickResult): Boolean {
        if (!result.done) return false
        router.pushItems(ItemSelectParams(result.picked, result.progress.toBuildHeadliner(), params.championId, params.mode))
        return true
    }

    // 시스템 뒤로가기 = 나가기 확인(android-mapping §6). 서랍이 열려 있으면 SideDrawer 것이 뒤에 선언돼 먼저 받는다.
    BackHandler { router.closeDraft.confirmExit(t("exitConfirmAram"), cancel = t("exitCancel"), ok = t("exitOk")) }

    SideDrawer(
        open = drawerOpen,
        onOpenChange = { drawerOpen = it },
        swipeEnabled = introDone,
        panel = { w -> PickedDrawer(picked, w, params.championId, progress.toBuildHeadliner()) },
    ) {
        Box(Modifier.fillMaxSize().background(palette.surface.base)) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)).iosLandscapeSides()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = HEADER_PAD, vertical = Spacing.two),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassButton(
                        onClick = { router.closeDraft.confirmExit(t("exitConfirmAram"), cancel = t("exitCancel"), ok = t("exitOk")) },
                        icon = Sf("xmark"), contentDescription = t("exit"),
                    )
                    Box(contentAlignment = Alignment.Center) {
                        // 라운드 표시가 헤더 한가운데 남도록 로고는 pill 왼쪽 바깥 12에 띄운다.
                        val logoH = HeadlinerAssets.logoBoxHeight(progress.id, HEADER_LOGO_INK)
                        val logoW = logoH * HeadlinerAssets.logo(progress.id).aspect
                        val name = data.headlinerTexts.headliners[progress.id.id]?.name.orEmpty()
                        HeadlinerLogo(
                            progress.id, logoH,
                            Modifier.align(Alignment.CenterStart).offset(x = -(logoW + Spacing.double)).semantics { contentDescription = name },
                            plain = true,
                        )
                        GlassSurface(shape = Radius.shape(Radius.full)) {
                            Column(
                                Modifier.padding(horizontal = Spacing.four, vertical = Spacing.one),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing.half),
                            ) {
                                Text(
                                    t(if (needsSkillPick) "skillRound" else "round"),
                                    style = rnText(TypeStyle.Label).copy(fontWeight = FontWeight.ExtraBold), color = palette.text.primary,
                                )
                                RoundIndicator(minOf(round, totalRounds), totalRounds)
                            }
                        }
                    }
                    GlassButton(onClick = { drawerOpen = true }, icon = Sf("list.bullet"), contentDescription = t("picks"))
                }

                if (introDone) {
                    CardRow(((screenH.value * CARD_TOP_RATIO).roundToInt()).dp) {
                        if (needsSkillPick) {
                            HeadlinerRules.skillChoices(progress.skills).forEachIndexed { i, skill ->
                                key(anim.roundKey, skill) {
                                    SkillCard(
                                        skill, params.championId, i, cardWidth, anim.exitModes[i], anim.entryModes[i],
                                        disabled = anim.animating,
                                        onPick = { anim.pick(i) { leaveIfDone(mutate { draft.pickSkill(skill) }) } },
                                    )
                                }
                            }
                        } else {
                            currentCards.forEachIndexed { i, aug ->
                                val sticker = slotStickers.getOrNull(i)
                                key(anim.roundKey, aug.id) {
                                    AramCard(
                                        aug, i, cardWidth, anim.exitModes[i], anim.entryModes[i],
                                        disabled = anim.animating,
                                        rerolled = rerolled[i],
                                        hacked = hacked,
                                        onPick = { anim.pick(i) { leaveIfDone(mutate { draft.pick(i) }) } },
                                        onReroll = { anim.reroll(i) { mutate { draft.reroll(i) } } },
                                        badge = when {
                                            bonusId == HeadlinerId.Kda -> ({ KdaBadge() })
                                            bonusId == HeadlinerId.Worlds -> ({ WorldsBadge(cardWidth) })
                                            sticker != null -> ({ StickerMark(sticker, aug.rarity) })
                                            else -> null
                                        },
                                        footer = if (progress.id == HeadlinerId.Heartsteel) ({ StickerLabel(sticker, cardWidth) }) else null,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!introDone) HeadlinerReveal(progress.id, onDone = { introDone = true })
        }
    }
}

private val DOT = 8.dp

/** 라운드 점 + "n / total" (RN `round-indicator.tsx`). 칼바람만 써서 이 폴더에 둔다. */
@Composable
private fun RoundIndicator(round: Int, total: Int) {
    val palette = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.one), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            Box(Modifier.size(DOT).background(if (i < round) palette.accent.default else palette.border.strong, CircleShape))
        }
        Text("$round / $total", Modifier.padding(start = Spacing.two), style = rnText(TypeStyle.Caption), color = palette.text.secondary)
    }
}
