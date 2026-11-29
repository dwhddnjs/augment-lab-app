package com.augmentlab.app.boot

import android.content.Context
import androidx.compose.runtime.Composable
import com.augmentlab.core.settings.AppSettings

// 스텁 — A-06c가 넘겨받는다.

/** 부팅 순서 (app-shell §5). Activity onCreate에서 화면을 그리기 전에 한 번. */
object Boot {
    fun start(context: Context, settings: AppSettings) {
        settings.reload()
    }
}

/** 스플래시·첫 실행 설치 화면. 셸이 맨 위 레이어로 깐다(아래에 메인 UI가 그려진다). */
@Composable
fun BootOverlay() {}
