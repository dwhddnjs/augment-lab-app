package com.augmentlab.feature.tierlist.list

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.augmentlab.ui.design.Spacing

// 스텁 — A-30이 넘겨받는다. 홈(A-20) 아래쪽에 붙는 티어리스트 상위 섹션(셸이 허락한 화면 간 참조 예외).
@Composable
fun TopTierSection() {
    Text("TopTierSection", Modifier.padding(Spacing.three))
}
