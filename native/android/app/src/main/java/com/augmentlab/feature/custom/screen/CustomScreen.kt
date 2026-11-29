package com.augmentlab.feature.custom.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.app.shell.LocalRouter

import com.augmentlab.ui.design.Spacing

// 스텁 — A-29d가 넘겨받는다. "저장(가짜 id)"·"나가기"는 A-06b 닫기 흐름 확인용 임시 버튼이고 A-29d가 지운다.
@Composable
fun CustomScreen(championId: String) {
    val router = LocalRouter.current
    Column(Modifier.fillMaxSize().padding(Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.three)) {
        Text("CustomScreen $championId")

        Text("저장(가짜 id)", Modifier.clickable { router.closeDraft.openBuild("fake") })
        Text("나가기", Modifier.clickable { router.closeDraft.confirmExit("나갈까요?", cancel = "취소", ok = "나가기") })
    }
}
