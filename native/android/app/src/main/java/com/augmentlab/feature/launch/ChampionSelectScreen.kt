package com.augmentlab.feature.launch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.AramParams
import com.augmentlab.app.shell.Draft
import com.augmentlab.app.shell.LaunchMode
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.ui.design.Spacing

// 스텁 — A-23이 넘겨받는다. 셸이 전체 높이 시트(ModalBottomSheet) 안에 그린다.
@Composable
fun ChampionSelectScreen(mode: LaunchMode, headliner: HeadlinerId?) {
    val router = LocalRouter.current
    Column(Modifier.fillMaxSize().padding(Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.three)) {
        Text("ChampionSelectScreen mode=${mode.id} headliner=${headliner?.id}")
        Text("시작(Ahri)", Modifier.clickable {
            router.startDraft(if (mode == LaunchMode.Custom) Draft.Custom("Ahri") else Draft.Aram(AramParams("Ahri", headliner = headliner)))
        })
        Text("닫기", Modifier.clickable { router.dismissSheet() })
    }
}
