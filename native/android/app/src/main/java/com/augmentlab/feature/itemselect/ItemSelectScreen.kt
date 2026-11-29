package com.augmentlab.feature.itemselect

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.app.shell.ItemSelectParams
import com.augmentlab.ui.design.Spacing

// 스텁 — A-28가 넘겨받는다. "저장(가짜 id)"·"나가기"는 A-06b 닫기 흐름 확인용 임시 버튼이고 A-28가 지운다.
@Composable
fun ItemSelectScreen(params: ItemSelectParams) {
    val router = LocalRouter.current
    Column(Modifier.fillMaxSize().padding(Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.three)) {
        Text("ItemSelectScreen $params")

        Text("저장(가짜 id)", Modifier.clickable { router.closeDraft.openBuild("fake") })
        Text("나가기", Modifier.clickable { router.closeDraft.confirmExit("나갈까요?", cancel = "취소", ok = "나가기") })
    }
}
