package com.augmentlab.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mi
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText

private val L = L10n(
    ko = mapOf("home" to "메인", "tierlist" to "티어리스트", "mypage" to "마이페이지", "plus" to "추가"),
    en = mapOf("home" to "Home", "tierlist" to "Tier List", "mypage" to "My Page", "plus" to "Add"),
)

private val BarHeight = Spacing.six + Spacing.three
private val PlusSize = 56.dp

/**
 * 하단 탭바 (design-system §2.10, RN `custom-tabs.tsx`). 메인 / 티어리스트 / 마이페이지 / 원형 `+` 순.
 * `+`는 탭 전환 없이 모드 선택만 연다. 눌림 표시(물결) 없음 — RN Pressable도 없었다.
 */
@Composable
fun CustomTabBar(router: Router) {
    val p = LocalPalette.current
    val t = L.t()
    // RN은 높이 80 안에 paddingBottom(하단 인셋)이 들어간다 → 내용 = 80 − 인셋.
    // 3버튼 내비(48dp)면 32dp가 되어 `+` 원이 넘치므로 원 크기는 지킨다.
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxWidth().background(p.surface.base)) {
        Box(Modifier.fillMaxWidth().height(hairline()).background(p.border.default))
        Row(Modifier.fillMaxWidth().height(max(BarHeight - inset, PlusSize)).padding(horizontal = Spacing.three), verticalAlignment = Alignment.CenterVertically) {
            Side(router, AppTab.Home, "home", t("home"))
            Side(router, AppTab.Tierlist, "bar-chart", t("tierlist"))
            Side(router, AppTab.MyPage, "account-circle", t("mypage"))
            Box(
                Modifier.weight(1f).fillMaxHeight().plain(Role.Button) { router.showModeSelect() }.semantics { contentDescription = t("plus") },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(PlusSize).background(p.accent.default, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Mi("add"), 34.dp, tint = p.text.inverse)
                }
            }
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun RowScope.Side(router: Router, tab: AppTab, icon: String, label: String) {
    val p = LocalPalette.current
    val color = if (router.tab == tab) p.accent.default else p.text.secondary
    Column(
        Modifier.weight(1f).fillMaxHeight().plain(Role.Tab, selected = router.tab == tab) { router.selectTab(tab) },
        verticalArrangement = Arrangement.spacedBy(Spacing.half, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Mi(icon), 26.dp, tint = color)
        Text(label, color = color, style = rnText(TypeStyle.Caption.size, TypeStyle.Caption.lineHeight, FontWeight.SemiBold))
    }
}

/** 칸 전체가 눌리고 눌림 표시는 없다(iOS `NoFeedbackButtonStyle`) */
@Composable
private fun Modifier.plain(role: Role, selected: Boolean? = null, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return if (selected == null) clickable(source, indication = null, role = role, onClick = onClick)
    else selectable(selected, source, indication = null, role = role, onClick = onClick)
}
