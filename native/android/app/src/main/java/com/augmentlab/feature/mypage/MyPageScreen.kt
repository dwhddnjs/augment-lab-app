package com.augmentlab.feature.mypage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.app.shell.StackRoute
import com.augmentlab.ui.design.Spacing

// 스텁 — A-32가 넘겨받는다. 이동 버튼과 40줄은 셸 확인용(큰 제목 접힘)이고 A-32가 지운다.
@Composable
fun MyPageScreen() {
    val router = LocalRouter.current
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("→ 데이터 관리", Modifier.clickable { router.push(StackRoute.Data) }.padding(Spacing.three)) }
        items(40) { Text("MyPageScreen $it", Modifier.padding(Spacing.three)) }
    }
}
