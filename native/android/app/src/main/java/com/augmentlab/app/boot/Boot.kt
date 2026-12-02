package com.augmentlab.app.boot

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.augmentlab.app.cleanup.PorcanaCleanup
import com.augmentlab.R
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.images.ImagePrewarmEffect
import com.augmentlab.infra.images.PrewarmService
import com.augmentlab.infra.settings.SharedPreferencesStore
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Brand
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext

/**
 * 부팅 순서 (app-shell §5). Activity onCreate에서 화면을 그리기 전에 한 번.
 * Android는 증강연구소 기존 사용자가 없어 AsyncStorage 이관이 없다(storage §4) — porcana 잔여 정리는 A-45.
 * 세로 고정은 Manifest·셸(A-06b), 프리웜 시작은 [BootOverlay]가 첫 화면에서 한다(GameData가 필요하다).
 */
object Boot {
    fun start(context: Context, settings: AppSettings) {
        // porcana를 덮어 깐 첫 실행이면 남은 데이터를 지운다(A-45, 백그라운드 스레드)
        PorcanaCleanup.run(context)
        settings.reload()
    }
}

private val L = L10n(
    ko = mapOf("preparing" to "이미지 준비 중...", "hint" to "처음 한 번만 받아두면 다음부터는 바로 열려요"),
    en = mapOf("preparing" to "Preparing images", "hint" to "Just once — next time it opens instantly"),
)

/** 시스템 애니메이션 배율 무시(Reanimated처럼) */
private object RealTime : MotionDurationScale {
    override val scaleFactor = 1f
}

/** Reanimated `Easing.inOut(Easing.quad)` — FadeOut 기본 곡선 */
private fun inOutQuad(t: Float) = if (t < 0.5f) 2 * t * t else 1 - 2 * (1 - t) * (1 - t)

/** 아래 화면으로 터치가 새지 않게 막는다(RN 오버레이 View도 터치를 받아 아래로 넘기지 않는다). */
private fun Modifier.blockTouches() = pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }

/**
 * 스플래시·첫 실행 설치 화면. 셸이 맨 위 레이어로 깐다(아래에 메인 UI가 그려진다).
 * 첫 화면에서 [PrewarmService]를 만들어 시작하고, 앱이 앞으로 올 때마다 보충한다(A-05). 완료 플래그는 동기로 읽어
 * 첫 프레임부터 설치 화면 여부가 정해진다 — RN의 "플래그 확인 중" 상태가 없다.
 */
@Composable
fun BootOverlay() {
    val context = LocalContext.current
    val data = LocalGameData.current
    // 이미지 URL은 로케일과 무관해 처음 데이터로 한 번만 만든다.
    val prewarm = remember { PrewarmService(context, data, SharedPreferencesStore(context)) }
    ImagePrewarmEffect(prewarm)

    // §3.2 100%가 되면 450ms 페이드 — 그 아래 메인이 드러난다.
    AnimatedVisibility(
        prewarm.showSetup,
        enter = EnterTransition.None,
        exit = fadeOut(tween(SETUP_FADE_MS, easing = ::inOutQuad)),
    ) { SetupScreen(prewarm.progress) }

    AnimatedSplashOverlay()
}

private const val SETUP_FADE_MS = 450
private const val SPLASH_MS = 600

/** Reanimated `Easing.elastic(bounciness)` */
private fun elastic(t: Float, bounciness: Float = 0.7f) =
    1 - cos(t * PI / 2).pow(3).toFloat() * cos(t * bounciness * PI).toFloat()

/**
 * 네이티브 스플래시가 걷힌 뒤 같은 배경색 판을 한 번 페이드아웃시켜 첫 화면으로 넘긴다 (RN `animated-splash-overlay.tsx`, §3.1).
 * 600ms 키프레임: 0–20% 불투명, 20–70% 1→0(elastic 0.7), 이후 0. 끝나면 빠진다.
 * 키프레임의 scale(화면높이/90 → 1)은 단색 판이라 보이지 않아 뺐다.
 */
@Composable
private fun AnimatedSplashOverlay() {
    var visible by remember { mutableStateOf(true) }
    if (!visible) return
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        withContext(RealTime) { t.animateTo(1f, tween(SPLASH_MS, easing = LinearEasing)) }
        visible = false
    }
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                val u = ((t.value - 0.2f) / 0.5f).coerceIn(0f, 1f)
                alpha = (1 - elastic(u)).coerceIn(0f, 1f)
            }
            .background(Brand.splashBg)
            .blockTouches(),
    )
}

private val LOGO = 120.dp
private val BAR_WIDTH = 240.dp
private val BAR_HEIGHT = 6.dp
/** 진행 바 채움의 빛 `0 0 10px accent.subtle` — CSS blur 10 → σ 5 */
private val BAR_GLOW_SIGMA = 5.dp

/**
 * 첫 설치 때 아이콘을 받는 동안의 "리소스 준비" 화면 (RN `setup-screen.tsx`, §2.11). 로고 아래 진행률.
 * 진행 바 폭은 애니메이션하지 않는다. 채움의 빛은 트랙 밖으로 나가지 않는다(RN `overflow: hidden`).
 */
@Composable
private fun SetupScreen(progress: Float) {
    val palette = LocalPalette.current
    val t = L.t()
    val pct = (progress.coerceIn(0f, 1f) * 100).roundToInt()
    val pill = Radius.shape(Radius.full)

    Box(Modifier.fillMaxSize().background(palette.surface.base).blockTouches(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.brand_logo), null, Modifier.size(LOGO), contentScale = ContentScale.Fit)
            Column(Modifier.padding(top = Spacing.three).width(BAR_WIDTH)) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = Spacing.two),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(t("preparing"), style = rnText(TypeStyle.Caption), color = palette.text.secondary)
                    Text("$pct%", style = rnText(TypeStyle.Caption).copy(fontFeatureSettings = "tnum"), color = palette.accent.default)
                }
                Box(Modifier.fillMaxWidth().height(BAR_HEIGHT).clip(pill).background(palette.surface.raised)) {
                    Box(
                        Modifier.fillMaxWidth(pct / 100f).fillMaxHeight()
                            .dropShadow(pill) {
                                // Skia 마스크 반경: σ = 0.57735·r + 0.5
                                radius = max(0f, (BAR_GLOW_SIGMA.toPx() - 0.5f) / 0.57735f)
                                color = palette.accent.subtle
                            }
                            .background(palette.accent.default, pill),
                    )
                }
            }
        }
        Text(
            t("hint"), Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.six),
            style = rnText(TypeStyle.Caption), color = palette.text.tertiary,
        )
    }
}
