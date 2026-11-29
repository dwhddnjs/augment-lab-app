package com.augmentlab.feature.builddetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.ui.design.Spacing

// 스텁 — A-22가 넘겨받는다. 투명 헤더·휴지통·제목 페이드·인셋은 화면 몫(셸은 탭바만 덮는다).
@Composable
fun BuildDetailScreen(id: String, saved: Boolean) {
    val router = LocalRouter.current
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.three)) {
        Text("BuildDetailScreen id=$id saved=$saved")
        Text("← 뒤로", Modifier.clickable { router.back() })
    }
}
