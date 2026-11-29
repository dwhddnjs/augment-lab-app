package com.augmentlab.app.draft

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.augmentlab.app.shell.Draft
import com.augmentlab.app.shell.ItemSelectParams
import com.augmentlab.app.shell.Router
import com.augmentlab.feature.aram.screen.AramScreen
import com.augmentlab.feature.custom.screen.CustomScreen
import com.augmentlab.feature.itemselect.ItemSelectScreen
import com.augmentlab.ui.design.LocalPalette
import kotlinx.coroutines.delay

/** 드래프트 한 겹. 칼바람 위에 아이템을 쌓는다(갈아 끼우면 회전이 뒤집힌다). */
private sealed interface DraftLayer {
    val screenName: String

    data class Base(val draft: Draft) : DraftLayer {
        override val screenName = if (draft is Draft.Custom) "/custom" else "/aram"
    }

    data class Items(val params: ItemSelectParams) : DraftLayer {
        override val screenName = "/aram-items"
    }
}

private data class ConfirmRequest(val title: String, val message: String?, val cancel: String, val ok: String, val onConfirm: () -> Unit)

/** 회전이 안 오는 기기(태블릿은 방향 요청을 무시한다 — targetSdk 36, 멀티 윈도)에서 화면 교체를 마냥 기다리지 않게 */
private const val ROTATION_TIMEOUT_MS = 1500L

/**
 * 가로 풀스크린 드래프트(칼바람 → 아이템 / 커스텀)를 띄우고 닫는다 (app-shell §3, android-mapping §5·§7).
 *
 * - **창**: 챔피언 시트(ModalBottomSheet)가 별도 창이라 드래프트도 전체 화면 Dialog 창으로 그 위에 띄운다(iOS fullScreen과 같은 구조).
 *   닫을 때 시트와 드래프트를 한 프레임에 같이 걷는다.
 * - **회전**: 방향을 먼저 요청하고, 설정이 실제로 그 방향이 된 프레임에 화면을 바꾼다(또는 1.5초 뒤).
 *   회전 중 화면은 시스템이 얼려 두고 crossfade로 넘긴다(`rotationAnimation`) → 도는 빈 화면·세로→가로→세로 흔들림이 없다.
 *   들어갈 때: 투명 창을 미리 띄워 두고(시트가 그대로 보인다) 가로가 오면 드래프트를 드러낸다.
 *   닫을 때: 세로를 요청하고 드래프트를 그대로 두었다가, 세로가 오면 걷는다.
 * - 모든 닫기 경로가 [close] 하나를 지난다.
 */
class DraftPresenter(private val router: Router) {
    private var layers by mutableStateOf<List<DraftLayer>>(emptyList())
    private var closing by mutableStateOf(false)
    private var confirmRequest by mutableStateOf<ConfirmRequest?>(null)
    private var activity: Activity? = null

    /** 이미 떠 있으면 무시한다(✓ 연타 가드). */
    fun start(draft: Draft) {
        if (layers.isNotEmpty()) return
        layers = listOf(DraftLayer.Base(draft))
        rotate(landscape = true)
    }

    /** 칼바람 위에 쌓는다. 딥링크로 아이템만 들어오면 아이템만 띄운다. */
    fun pushItems(params: ItemSelectParams) {
        if (closing || layers.lastOrNull() is DraftLayer.Items) return
        if (layers.isEmpty()) rotate(landscape = true)
        layers = layers + DraftLayer.Items(params)
    }

    /** 드래프트 전체(시트 포함)를 닫고 세로로 돌린다. 모든 닫기 경로가 여길 지난다(android-mapping §7). */
    fun close() {
        if (layers.isEmpty() || closing) return
        confirmRequest = null
        closing = true
        // 시트는 지금 걷는다 — 아직 불투명한 가로 드래프트가 덮고 있어 보이지 않는다.
        // 세로가 온 뒤에 걷으면 세로 홈 위에 시트가 한 프레임 남는다.
        router.dismissSheet()
        rotate(landscape = false)
    }

    /** 나가기 확인창. 확인이면 `onConfirm`. 취소하면 아무 일도 없다. */
    fun confirm(title: String, message: String? = null, cancel: String, ok: String, onConfirm: () -> Unit) {
        confirmRequest = ConfirmRequest(title, message, cancel, ok, onConfirm)
    }

    /** 맨 위 드래프트의 분석 이름(`/aram`·`/aram-items`·`/custom`). 없으면 null. 셸이 읽는다. */
    val screenName: String? get() = layers.lastOrNull()?.screenName

    private fun rotate(landscape: Boolean) {
        activity?.requestedOrientation =
            if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    /** 세로가 왔다 — 드래프트 창을 걷는다. 저장 경로의 빌드 상세는 이미 밑에 깔려 있다(CloseDraft). */
    private fun finishClose() {
        layers = emptyList()
        closing = false
    }

    /** 셸이 루트 맨 위에 그린다(A-06a). */
    @Composable
    fun Content() {
        val activity = LocalActivity.current
        DisposableEffect(activity) {
            this@DraftPresenter.activity = activity
            onDispose { this@DraftPresenter.activity = null }
        }
        if (layers.isEmpty()) return

        val wantLandscape = !closing
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        var timedOut by remember(wantLandscape) { mutableStateOf(false) }
        LaunchedEffect(wantLandscape) {
            delay(ROTATION_TIMEOUT_MS)
            timedOut = true
        }
        val settled = isLandscape == wantLandscape || timedOut
        if (closing && settled) SideEffect { finishClose() }
        // 들어갈 때는 가로가 올 때까지 투명(밑의 시트가 보인다). 닫을 때는 세로가 올 때까지만 그린다 —
        // 세로가 온 프레임에 그리면 세로로 다시 짠 드래프트가 한 프레임 보인다.
        val show = if (closing) !settled else settled

        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            val view = LocalView.current
            val window = (view.parent as DialogWindowProvider).window
            SideEffect { window.styleAsDraft(view, hideBars = show) }
            // 시스템 뒤로가기: 드래프트 화면(A-25b·A-28·A-29d)이 각자 BackHandler로 자기 나가기 확인창(confirmExit)을 띄운다.
            // 화면이 받지 않은 뒤로가기는 여기서 삼킨다 — 밑의 시트·스택이 드래프트 뒤에서 닫히면 안 된다.
            BackHandler {}
            if (show) DraftLayers()
            confirmRequest?.let { ConfirmDialog(it) }
        }
    }

    @Composable
    private fun DraftLayers() {
        Box(Modifier.fillMaxSize().background(LocalPalette.current.surface.base)) {
            layers.forEachIndexed { i, layer ->
                key(i) {
                    // 위에 쌓는 층(아이템)은 0.3초 페이드로 나타난다. 맨 아래 층은 회전 crossfade가 맡는다.
                    val shown = remember { mutableStateOf(i == 0) }
                    LaunchedEffect(Unit) { shown.value = true }
                    AnimatedVisibility(shown.value, enter = fadeIn(tween(300)), exit = fadeOut(tween(300))) {
                        when (layer) {
                            is DraftLayer.Base -> when (val d = layer.draft) {
                                is Draft.Aram -> AramScreen(d.params)
                                is Draft.Custom -> CustomScreen(d.championId)
                            }
                            is DraftLayer.Items -> ItemSelectScreen(layer.params)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ConfirmDialog(req: ConfirmRequest) {
        val p = LocalPalette.current
        AlertDialog(
            onDismissRequest = { confirmRequest = null },
            title = { Text(req.title) },
            text = req.message?.let { { Text(it) } },
            dismissButton = { TextButton(onClick = { confirmRequest = null }) { Text(req.cancel, color = p.text.primary) } },
            confirmButton = {
                TextButton(onClick = {
                    confirmRequest = null
                    req.onConfirm()
                }) { Text(req.ok, color = p.status.danger) }
            },
            containerColor = p.surface.raised,
        )
    }
}

/**
 * 드래프트 창: 화면 전체(노치 쪽까지), 어둡게 깔기 없음, 드래프트가 보일 때만 시스템 바 숨김(스와이프로 잠깐 보임) + 밝은 아이콘.
 * 미리 숨기면 시트 위에서 상태바가 먼저 사라지며 화면이 들썩인다.
 * 회전은 crossfade — 시스템이 창을 90° 돌리는 모습을 보이지 않는다(최상단 전체 화면 창의 값이 쓰인다).
 */
private fun Window.styleAsDraft(view: android.view.View, hideBars: Boolean) {
    setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
    setDimAmount(0f)
    setWindowAnimations(0)
    attributes = attributes.apply {
        rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_CROSSFADE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
    WindowCompat.getInsetsController(this, view).run {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideBars) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.systemBars())
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
}
