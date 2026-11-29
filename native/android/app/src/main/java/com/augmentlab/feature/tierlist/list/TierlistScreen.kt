package com.augmentlab.feature.tierlist.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.LocalRouter

import com.augmentlab.ui.design.Spacing

// 스텁 — A-30가 넘겨받는다. 이동 버튼과 40줄은 셸 확인용(큰 제목 접힘)이고 A-30가 지운다.
@Composable
fun TierlistScreen() {
    val router = LocalRouter.current
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("→ 챔피언 266", Modifier.clickable { router.presentTierlistChampion("266") }.padding(Spacing.three)) }
        items(40) { Text("TierlistScreen $it", Modifier.padding(Spacing.three)) }
    }
}
