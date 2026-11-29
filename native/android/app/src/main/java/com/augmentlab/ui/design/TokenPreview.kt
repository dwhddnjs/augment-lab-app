package com.augmentlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.Tier

// 토큰 스와치 — RN theme.ts와 눈으로 비교할 때 Android Studio Preview에서 연다. 앱 화면에는 쓰지 않는다.
@Composable
private fun TokenSwatches() {
    val p = LocalPalette.current
    Column(
        Modifier.surfaceBackground().verticalScroll(rememberScrollState()).padding(Spacing.three),
        verticalArrangement = Arrangement.spacedBy(Spacing.three),
    ) {
        SwatchRow("surface", listOf(p.surface.base, p.surface.raised, p.surface.sunken, p.surface.overlay))
        SwatchRow("text", listOf(p.text.primary, p.text.secondary, p.text.tertiary, p.text.disabled, p.text.inverse))
        SwatchRow("border", listOf(p.border.default, p.border.subtle, p.border.strong))
        SwatchRow("accent", listOf(p.accent.default, p.accent.subtle, p.status.danger))
        SwatchRow("rarity", Rarity.entries.map { RarityColors.color(it, p.isDark) })
        SwatchRow("tier", Tier.entries.map { TierColors.color(it, p.isDark) })
        TypeStyle.entries.forEach { Text("증강 연구소 ${it.size.toInt()}", style = rnText(it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
            listOf(Sf("xmark"), Mci("refresh"), Mci("snowflake"), Mi("account-circle")).forEach { Icon(it, 24.dp, tint = p.accent.default) }
        }
    }
}

@Composable
private fun SwatchRow(name: String, colors: List<Color>) {
    val p = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = rnText(TypeStyle.Caption), color = p.text.secondary, modifier = Modifier.width(56.dp))
        colors.forEach {
            Box(Modifier.size(36.dp).background(it, Radius.shape(Radius.md)).border(1.dp, p.border.default, Radius.shape(Radius.md)))
        }
    }
}

@Preview(name = "다크") @Composable private fun DarkPreview() = ProvidePalette(dark = true) { TokenSwatches() }
@Preview(name = "라이트") @Composable private fun LightPreview() = ProvidePalette(dark = false) { TokenSwatches() }
