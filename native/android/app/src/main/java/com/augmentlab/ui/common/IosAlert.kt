package com.augmentlab.ui.common

import androidx.activity.compose.BackHandler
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
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable

/**
 * iOS 26 알림 치수 — 드래프트 나가기 알림 3x 캡처(2026-12-05).
 * 폭 320 · 위 21.7 · 제목 17 medium · 제목 아래 20 · 캡슐 버튼 48(사이 8, 좌우 16, 아래 14.5).
 */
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
    Dialog(
        onDismissRequest = if (cancel != null) onCancel else onConfirm,
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        // 창은 패널 크기 그대로 둔다 — 화면을 덮는 창이면 시스템 바 표시를 가져가 드래프트(전체 화면)에서 상태 바가 튀어나온다.
        // 뒤 딤은 창 딤으로(iOS 50%).
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val dim = p.ios.sheetScrim.alpha
        LaunchedEffect(window, dim) { window?.setDimAmount(dim) }
        val shown = remember { Animatable(0f) }
        LaunchedEffect(Unit) { shown.animateTo(1f, tween(Alert.IN_MS)) }
        BackHandler { if (cancel != null) onCancel() else onConfirm() }
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        Box(contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(Alert.Radius)
            Column(
                Modifier
                    .offset(y = if (landscape) -Alert.LandscapeLift else 0.dp)
                    .graphicsLayer { val s = 1.1f - 0.1f * shown.value; scaleX = s; scaleY = s; alpha = shown.value }
                    .widthIn(max = Alert.Width).fillMaxWidth()
                    .clip(shape)
                    .background(p.ios.alertFill, shape)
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
                    title, textModifier.padding(top = if (lead) Alert.LeadNudge else 0.dp), color = p.ios.label, textAlign = if (lead) TextAlign.Start else TextAlign.Center,
                    style = rnText(Alert.TITLE, Alert.TITLE_LINE, if (lead) FontWeight.SemiBold else FontWeight.Medium),
                )
                if (message != null) Text(
                    message, textModifier.padding(top = Alert.MessageTop), color = p.ios.alertMessage, textAlign = TextAlign.Start,
                    style = rnText(Alert.MESSAGE, Alert.MESSAGE_LINE, FontWeight.Normal),
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = Alert.TitleToButtons - if (lead) Alert.LeadNudge else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(Alert.ButtonGap),
                ) {
                    if (cancel != null) AlertButton(cancel, p.ios.label, Modifier.weight(1f), onCancel)
                    AlertButton(confirm, if (destructive) p.ios.destructive else p.ios.label, Modifier.weight(1f), onConfirm)
                }
            }
        }
    }
}

@Composable
private fun AlertButton(label: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(Alert.Button).clip(CircleShape).background(LocalPalette.current.ios.alertButton)
            .pressable(PressedOpacity.TILE, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = color, maxLines = 1, style = rnText(Alert.BUTTON, Alert.BUTTON_LINE, FontWeight.SemiBold))
    }
}
