package com.augmentlab.feature.tierlist.champion

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.ui.design.Spacing

// 스텁 — A-31이 넘겨받는다. 셸이 전체 높이 시트 안에 그린다. key = 챔피언 **숫자 key**(id 아님).
@Composable
fun TierlistChampionScreen(key: String) {
    Text("TierlistChampionScreen key=$key", Modifier.fillMaxSize().padding(Spacing.three))
}
