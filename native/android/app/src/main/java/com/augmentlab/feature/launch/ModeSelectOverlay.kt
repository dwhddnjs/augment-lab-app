package com.augmentlab.feature.launch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.LaunchMode
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Spacing

// 스텁 — A-23이 넘겨받는다. 셸이 탭 위에 페이드(150ms)로 깐다.
@Composable
fun ModeSelectOverlay() {
    val router = LocalRouter.current
    Column(
        Modifier.fillMaxSize().background(LocalPalette.current.surface.overlay).clickable { router.back() },
        verticalArrangement = Arrangement.spacedBy(Spacing.four, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("ModeSelectOverlay")
        Text("칼바람", Modifier.clickable { router.presentChampionSelect(LaunchMode.Aram) })
        Text("커스텀", Modifier.clickable { router.presentChampionSelect(LaunchMode.Custom) })
    }
}
