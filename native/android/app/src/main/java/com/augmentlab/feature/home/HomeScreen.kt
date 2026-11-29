package com.augmentlab.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.LaunchMode
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.app.shell.StackRoute
import com.augmentlab.feature.tierlist.list.TopTierSection
import com.augmentlab.ui.design.Spacing

// 스텁 — A-20이 넘겨받는다. 이동 버튼과 40줄은 셸 확인용(큰 제목 접힘)이고 A-20이 지운다.
@Composable
fun HomeScreen() {
    val router = LocalRouter.current
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("HomeScreen") }
        item { Text("→ 내 빌드", Modifier.clickable { router.push(StackRoute.Builds) }.padding(Spacing.three)) }
        item { Text("→ 빌드 abc", Modifier.clickable { router.push(StackRoute.Build("abc")) }.padding(Spacing.three)) }
        item { Text("→ 챔피언 선택(칼바람)", Modifier.clickable { router.presentChampionSelect(LaunchMode.Aram) }.padding(Spacing.three)) }
        items(40) { Text("행 $it", Modifier.padding(Spacing.three)) }
        item { TopTierSection() }
    }
}
