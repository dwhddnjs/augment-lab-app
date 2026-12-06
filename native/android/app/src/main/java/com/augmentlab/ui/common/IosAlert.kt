package com.augmentlab.ui.common

import androidx.activity.compose.BackHandler
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.Text
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.rnText
import androidx.compose.ui.text.style.LineBreak
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable

/**
 * iOS 26 알림 치수 — 드래프트 나가기 알림 3x 캡처(2026-12-05).
 * 폭 320 · 위 21.7 · 제목 17 medium · 제목 아래 20 · 캡슐 버튼 48(사이 8, 좌우 16, 아래 14.5).
 */
/** 창 흐림 반경(px) ÷ 원하는 σ(px) — SurfaceFlinger 흐림은 반경의 절반쯤이 σ다(에뮬레이터에서 iOS 캡처와 맞춤) */
private const val WINDOW_BLUR_PER_SIGMA = 2f

private object Alert {
    val Width = 320.dp
    val Radius = 34.dp
    val PadTop = 21.65.dp
    val PadSide = 16.dp
    val PadBottom = 14.5.dp
    val TitleToButtons = 19.9.dp
    /** 메시지가 있으면 iOS 26은 제목·메시지를 왼쪽 정렬한다: 글자 시작 30(패널 안쪽 16 + 14) · 제목→메시지 6.25 · 아래 15 (라이트 커스텀 종료 알림 3x 캡처) */
    val MessageTop = 6.25.dp
    val TextInset = 13.2.dp
    /** 한글 제목·메시지가 Noto 줄 상자에서 0.7 위에 앉는다 — 메시지 알림만 내리고 버튼 간격에서 뺀다 */
    val LeadNudge = 0.7.dp
    val PadBottomWithMessage = 15.dp
    val Button = 48.dp
    val ButtonGap = Spacing.two
    val Rim = 1.dp
    /** iOS 알림 유리 뒤 흐림 σ 6pt(라이트·다크 캡처 맞춤). 창 흐림 반경은 실측으로 σ에 맞춘 값 */
    val BlurRadius = 6.dp
    /** 패널 바깥 그림자(iOS 알림 전후 캡처 비: 아래 -5.6%, 옆 -4.1%, 위 -2.5%, 30 밖에서 사라짐) — σ 16, 아래 4.4 */
    val ShadowRadius = 28.dp
    val ShadowY = 4.4.dp
    const val TITLE = 17f
    const val TITLE_LINE = 20.3f
    const val MESSAGE = 15f
    const val MESSAGE_LINE = 20f
    const val BUTTON = 17f
    const val BUTTON_LINE = 22f
    const val IN_MS = 250
    /** iOS는 가로에서 홈 막대 줄(아래 21)을 뺀 영역 가운데에 둔다 → 화면 가운데보다 10.5 위 */
    val LandscapeLift = 10.5.dp
}

/**
 * 알림 버튼 글자색. iOS는 탭 셸이 `.tint(accent)`를 주므로 그 안의 SwiftUI 알림 버튼(취소·확인)이 액센트가 되고,
 * 드래프트 알림(UIAlertController, 틴트 없음)은 기본 글자색이다 — 셸이 액센트를 넣어 준다.
 */
val LocalAlertTint = staticCompositionLocalOf<Color?> { null }

/** 떠 있는 알림 수 — iOS처럼 알림이 뜨면 뒤 틴트(탭바 선택 색)를 회색으로 바꾸는 데 쓴다 */
object IosAlertState {
    var shown by mutableIntStateOf(0)
        private set
    internal fun add(d: Int) { shown += d }
    /** 떠 있는 패널의 화면 위치(px)와 나타난 정도 — 앱 창이 그 둘레에 그림자를 그린다([AlertShadowLayer]) */
    internal var panel by mutableStateOf<Rect?>(null)
    internal var panelShown by mutableFloatStateOf(0f)
}

/**
 * 알림 패널 바깥 그림자. 알림 창은 패널 크기라(창 흐림이 패널 밖으로 번지지 않게) 그 밖에 못 그린다 —
 * 그래서 앱 창 맨 위에서, 창 딤 아래에 그린다(iOS도 그림자가 딤 위 비율로 같다). 패널 자리는 비워 뒤 흐림 색을 바꾸지 않는다.
 */
@Composable
fun AlertShadowLayer() {
    val panel = IosAlertState.panel ?: return
    val alpha = LocalPalette.current.ios.alertShadowAlpha
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(Alert.Radius)
    Box(
        Modifier.fillMaxSize().onPlaced { origin = it.positionOnScreen() }.drawWithContent {
            val hole = Path().apply { addRoundRect(RoundRect(panel.translate(-origin), CornerRadius(Alert.Radius.toPx()))) }
            clipPath(hole, ClipOp.Difference) { this@drawWithContent.drawContent() }
        },
    ) {
        Box(
            Modifier
                .offset { IntOffset((panel.left - origin.x).roundToInt(), (panel.top - origin.y).roundToInt()) }
                .size(with(density) { panel.width.toDp() }, with(density) { panel.height.toDp() })
                .dropShadow(shape, Shadow(Alert.ShadowRadius, Color.Black, offset = DpOffset(0.dp, Alert.ShadowY), alpha = alpha * IosAlertState.panelShown)),
        )
    }
}

/**
 * iOS 26 알림 — 가운데 유리 패널 + 캡슐 버튼(취소 왼쪽 · 확인 오른쪽). 바깥을 눌러도 닫히지 않는다(iOS와 같다).
 * 뒤로 가기는 취소(취소가 없으면 확인). [destructive]면 확인 글자가 시스템 빨강.
 */
@Composable
fun IosAlert(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    message: String? = null,
    cancel: String? = null,
    onCancel: () -> Unit = {},
    destructive: Boolean = false,
) {
    val p = LocalPalette.current
    val tint = LocalAlertTint.current ?: p.ios.label
    DisposableEffect(Unit) { IosAlertState.add(1); onDispose { IosAlertState.add(-1) } }
    Dialog(
        onDismissRequest = if (cancel != null) onCancel else onConfirm,
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        // 창은 패널 크기 그대로 둔다 — 화면을 덮는 창이면 시스템 바 표시를 가져가 드래프트(전체 화면)에서 상태 바가 튀어나온다.
        // 뒤 딤은 창 딤으로(iOS 50%).
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val dim = p.ios.alertScrim.alpha
        val density = LocalDensity.current
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        // 창(=패널 크기)을 가로에서 10.5 올린다 — 창 흐림 영역이 패널과 같이 움직이게 offset 대신 창 위치로.
        LaunchedEffect(window, dim, landscape) {
            window ?: return@LaunchedEffect
            window.setDimAmount(dim)
            window.attributes = window.attributes.apply {
                gravity = Gravity.CENTER
                y = if (landscape) -with(density) { Alert.LandscapeLift.roundToPx() } else 0
                // 창 폭 = 패널 폭(320) — 넓으면 창 흐림이 패널 밖 사각형까지 번진다
                width = with(density) { Alert.Width.roundToPx() }
                height = WindowManager.LayoutParams.WRAP_CONTENT
            }
        }
        // 뒤 흐림: Android 12+이고 기기가 창 흐림을 켤 때만. 아니면 불투명 근사색.
        val blur = window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && window.windowManager.isCrossWindowBlurEnabled
        val shown = remember { Animatable(0f) }
        LaunchedEffect(Unit) { shown.animateTo(1f, tween(Alert.IN_MS)) }
        if (blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LaunchedEffect(window) {
            val radius = with(density) { Alert.Radius.toPx() }
            window!!.setBackgroundDrawable(GradientDrawable().apply { cornerRadius = radius; setColor(android.graphics.Color.TRANSPARENT) })
            val px = with(density) { Alert.BlurRadius.toPx() } * WINDOW_BLUR_PER_SIGMA
            snapshotFlow { shown.value }.collect { window.setBackgroundBlurRadius((px * it).toInt()) }
        }
        BackHandler { if (cancel != null) onCancel() else onConfirm() }
        LaunchedEffect(Unit) { snapshotFlow { shown.value }.collect { IosAlertState.panelShown = it } }
        DisposableEffect(Unit) { onDispose { IosAlertState.panel = null } }
        Box(contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(Alert.Radius)
            Column(
                Modifier
                    .graphicsLayer { val s = 1.1f - 0.1f * shown.value; scaleX = s; scaleY = s; alpha = shown.value }
                    .widthIn(max = Alert.Width).fillMaxWidth()
                    .onGloballyPositioned { IosAlertState.panel = Rect(it.positionOnScreen(), it.size.toSize()) }
                    .clip(shape)
                    .background(if (blur) p.ios.alertGlass else p.ios.alertFill, shape)
                    .border(Alert.Rim, Brush.verticalGradient(listOf(p.ios.alertRim, p.ios.alertFill)), shape)
                    .padding(
                        start = Alert.PadSide, end = Alert.PadSide, top = Alert.PadTop,
                        bottom = if (message != null) Alert.PadBottomWithMessage else Alert.PadBottom,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 제목만 있으면 가운데·medium, 메시지가 있으면 왼쪽 정렬·semibold 제목 + 보조색 메시지(iOS 26)
                val lead = message != null
                val textModifier = Modifier.fillMaxWidth().padding(horizontal = if (lead) Alert.TextInset else 0.dp)
                Text(
                    title, textModifier.padding(top = if (lead) Alert.LeadNudge else 0.dp), color = p.ios.alertTitle, textAlign = if (lead) TextAlign.Start else TextAlign.Center,
                    // UIAlertController는 한글을 음절 단위로 끊는다("지워/집니다") — 앱 본문(어절)과 다르다
                    style = rnText(Alert.TITLE, Alert.TITLE_LINE, if (lead) FontWeight.SemiBold else FontWeight.Medium).copy(lineBreak = LineBreak.Simple),
                )
                if (message != null) Text(
                    message, textModifier.padding(top = Alert.MessageTop), color = if (LocalAlertTint.current != null) p.ios.alertMessageShell else p.ios.alertMessage, textAlign = TextAlign.Start,
                    style = rnText(Alert.MESSAGE, Alert.MESSAGE_LINE, FontWeight.Normal).copy(lineBreak = LineBreak.Simple),
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = Alert.TitleToButtons - if (lead) Alert.LeadNudge else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(Alert.ButtonGap),
                ) {
                    val fill = if (blur) p.ios.alertButtonGlass else p.ios.alertButton
                    if (cancel != null) AlertButton(cancel, tint, fill, Modifier.weight(1f), onCancel)
                    AlertButton(confirm, if (destructive) p.ios.destructive else tint, fill, Modifier.weight(1f), onConfirm)
                }
            }
        }
    }
}

@Composable
private fun AlertButton(label: String, color: Color, fill: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(Alert.Button).clip(CircleShape).background(fill)
            .pressable(PressedOpacity.TILE, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = color, maxLines = 1, style = rnText(Alert.BUTTON, Alert.BUTTON_LINE, FontWeight.SemiBold))
    }
}
