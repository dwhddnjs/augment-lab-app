package com.augmentlab.feature.custom.selected

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.custom.CustomDraft
import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.Champion
import com.augmentlab.core.data.Item
import com.augmentlab.core.data.championTagLabel
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.images.RemoteImage
import com.augmentlab.infra.settings.LocalAppSettings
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
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.surface.GlassSurface
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable

private val L = L10n(
    ko = mapOf(
        "augments" to "증강", "items" to "아이템", "emptyAugment" to "카드를 넣어주세요", "emptyItem" to "아이템을 넣어주세요",
        "showAugments" to "증강 목록 보기", "showItems" to "아이템 목록 보기", "remove" to "제거",
        "info" to "정보", "change" to "변경", "reset" to "선택 초기화",
    ),
    en = mapOf(
        "augments" to "Augments", "items" to "Items", "emptyAugment" to "Drop a card here", "emptyItem" to "Drop an item here",
        "showAugments" to "Show augments", "showItems" to "Show items", "remove" to "Remove",
        "info" to "Info", "change" to "Change", "reset" to "Clear picks",
    ),
)

/**
 * 커스텀 화면 오른쪽(4.5) — 챔피언 행 + 담은 증강/아이템 5:5 두 칸 (RN `selected-panel.tsx`). spec/custom.md §2.
 * 행 탭은 제거가 아니라 **칸 전환**이다(헤더 토글까지 손을 옮기지 않아도 되고, 스크롤 중 오탭으로 지워지지 않는다). 제거는 x 배지 하나뿐.
 * 챔피언 변경은 `draft.copy(championId = id)` — 담은 것은 그대로다(오버레이는 라우트가 아니다).
 *
 * @param target 지금 담기는 칸 — 그 칸의 테두리를 켜고, 드롭 베일도 그 칸에만 얹는다.
 * @param dropping 드래그 중이고 손가락이 드롭 경계 안이다(A-29b `PickDrag.dropping`).
 * @param bottomInset 내비게이션 바 높이. 박스가 화면 끝까지 내려오므로 목록 안에서 띄운다.
 * @param onSwitchTarget 반대편 칸을 탭했다 — 헤더 토글과 같은 뒤집기
 */
@Composable
fun SelectedPanel(
    champion: Champion?,
    picked: List<Augment>,
    items: List<Item>,
    target: CustomDraft.PickTarget,
    dropping: Boolean,
    bottomInset: Dp,
    onSwitchTarget: () -> Unit,
    onRemove: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onShowStats: () -> Unit,
    onChangeChampion: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val view = LocalView.current
    // 지금 칸이면 null — 눌러도 아무 일이 없어야 한다.
    fun switchTo(kind: CustomDraft.PickTarget): (() -> Unit)? = if (target == kind) null else {
        {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) // iOS selection
            onSwitchTarget()
        }
    }
    val toAugment = switchTo(CustomDraft.PickTarget.Augment)
    val toItem = switchTo(CustomDraft.PickTarget.Item)

    Column(modifier.padding(horizontal = Spacing.two), verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
        SelectedChampionRow(champion, onShowStats, onChangeChampion, onClear)

        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
            PickColumn(
                t("augments"), "${picked.size}/${CustomDraft.MAX_AUGMENTS}", target == CustomDraft.PickTarget.Augment,
                dropping, toAugment, t("showAugments"), Modifier.weight(1f),
            ) {
                if (picked.isEmpty()) EmptyHint(t("emptyAugment"), toAugment)
                else PickList(bottomInset, toAugment) {
                    picked.forEach { augment ->
                        val tint = RarityColors.color(augment.rarity, p.isDark)
                        PickRow(tint, toAugment, t("remove"), { onRemove(augment.id) }) {
                            // 아이콘은 어두운 배경 자산이라 라이트에서도 어두운 톤(빌드 상세와 같다)
                            AugmentTile(augment.iconPath, augment.rarity, PICK_ROW_ICON, background = HeroOverlay.cardBase)
                            RowName(augment.name, tint)
                        }
                    }
                }
            }
            PickColumn(
                t("items"), "${items.size}/${Item.MAX_PER_BUILD}", target == CustomDraft.PickTarget.Item,
                dropping, toItem, t("showItems"), Modifier.weight(1f),
            ) {
                if (items.isEmpty()) EmptyHint(t("emptyItem"), toItem)
                else PickList(bottomInset, toItem) {
                    items.forEach { item ->
                        val md = Radius.shape(Radius.md)
                        PickRow(p.border.strong, toItem, t("remove"), { onRemoveItem(item.id) }) {
                            // 증강 타일과 같은 30 틀에 이미지만 0.75 — 나란한 두 목록의 아이콘 크기가 눈으로 같아진다.
                            Box(
                                Modifier.size(PICK_ROW_ICON).clip(md).background(HeroOverlay.cardBase).border(1.dp, p.border.subtle, md),
                                contentAlignment = Alignment.Center,
                            ) {
                                RemoteImage(
                                    data.cdn.itemImageUrl(item.imageKey),
                                    Modifier.clip(Radius.shape(Radius.sm)),
                                    size = PICK_ROW_IMAGE,
                                    contentScale = ContentScale.Fit,
                                )
                            }
                            RowName(item.name, p.text.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.RowName(text: String, color: Color) {
    Text(text, Modifier.weight(1f), color = color, style = rnText(11f, 14f, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun PickRow(accent: Color, onSwitch: (() -> Unit)?, removeLabel: String, onRemove: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth()) {
        // 이름에 한 글자라도 더 주려고 조인 간격(칸이 5:5라 여유가 없다). 오른쪽은 배지 자리를 비운다.
        Row(
            Modifier
                .fillMaxWidth()
                .pressable(if (onSwitch == null) 1f else PressedOpacity.ROW, enabled = onSwitch != null) { onSwitch?.invoke() }
                .leftAccentBackground(accent, p.surface.raised)
                .padding(top = Spacing.one, bottom = Spacing.one, start = Spacing.one + 3.dp, end = REMOVE_BADGE + Spacing.half),
            horizontalArrangement = Arrangement.spacedBy(Spacing.one),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        RemoveBadge(removeLabel, Modifier.align(Alignment.TopEnd), onRemove)
    }
}

private val CHAMPION_ICON = 44.dp
private val PILL_HEIGHT = 28.dp

/**
 * 커스텀 패널 맨 윗줄 — 챔피언 아이콘·이름·역할 + 동작 알약 셋 (RN `selected-champion-row.tsx`).
 * 챔피언을 못 찾았을 때(데이터에 없는 id)도 행은 그린다 — 숨기면 챔피언을 바꿀 유일한 진입점까지 사라진다. "정보"만 뺀다.
 * 재시작은 확인창 없이 바로 비운다.
 */
@Composable
internal fun SelectedChampionRow(champion: Champion?, onShowStats: () -> Unit, onChangeChampion: () -> Unit, onClear: () -> Unit) {
    val data = LocalGameData.current
    val locale = LocalAppSettings.current.locale
    val p = LocalPalette.current
    val t = L.t()
    val pillText = rnText(11f, 14f, FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalAlignment = Alignment.CenterVertically) {
        if (champion != null) {
            val md = Radius.shape(Radius.md)
            RemoteImage(data.cdn.championSquareUrl(champion.imageKey), Modifier.clip(md).border(1.5.dp, p.accent.default, md), size = CHAMPION_ICON)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(champion.name, style = rnText(TypeStyle.Label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    champion.tags.joinToString(" · ") { championTagLabel(it, locale) },
                    color = p.text.tertiary, style = rnText(TypeStyle.Caption), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Pill(t("info"), onShowStats) { Text(t("info"), Modifier.padding(horizontal = Spacing.double), style = pillText) }
        } else {
            Spacer(Modifier.weight(1f))
        }
        Pill(t("change"), onChangeChampion) {
            Text(t("change"), Modifier.padding(horizontal = Spacing.double), color = p.accent.default, style = pillText)
        }
        Pill(t("reset"), onClear) {
            // 아이콘뿐이라 이름을 따로 단다(RN accessibilityLabel "선택 초기화")
            val resetLabel = t("reset")
            Box(Modifier.width(PILL_HEIGHT).semantics { contentDescription = resetLabel }, contentAlignment = Alignment.Center) {
                Icon(Mci("restart"), 16.dp, tint = p.status.danger)
            }
        }
    }
}

/**
 * 동작 버튼 공통 껍데기. 단색 알약은 패널 배경과 톤이 겹쳐 버튼으로 안 읽혀서,
 * 헤더 버튼과 같은 표면 재질 + 진한 테두리로 "떠 있는 컨트롤"임을 재질로 구분한다.
 */
@Composable
private fun Pill(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    GlassSurface(
        Modifier
            .pressable(PressedOpacity.GLASS_PILL, onClickLabel = label, onClick = onClick)
            .border(1.dp, LocalPalette.current.border.strong, CircleShape)
            .height(PILL_HEIGHT),
        shape = CircleShape,
    ) {
        Box(Modifier.align(Alignment.Center)) { content() }
    }
}
