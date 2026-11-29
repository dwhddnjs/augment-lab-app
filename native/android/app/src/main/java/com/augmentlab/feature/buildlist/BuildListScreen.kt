package com.augmentlab.feature.buildlist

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

// 스텁 — A-21이 넘겨받는다.
@Composable
fun BuildListScreen() {
    val router = LocalRouter.current
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("→ 빌드 abc", Modifier.clickable { router.push(StackRoute.Build("abc")) }.padding(Spacing.three)) }
        items(40) { Text("BuildListScreen $it", Modifier.padding(Spacing.three)) }
    }
}
