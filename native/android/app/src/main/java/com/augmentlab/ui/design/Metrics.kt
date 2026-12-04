package com.augmentlab.ui.design

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** 간격 (`Spacing`) */
object Spacing {
    val half = 2.dp
    val one = 4.dp
    val two = 8.dp
    val double = 12.dp
    val three = 16.dp
    val four = 24.dp
    val five = 32.dp
    val six = 64.dp
}

/**
 * 모서리 반경 (`Radius`). iOS는 squircle(continuous)이지만 Compose엔 없어 원호 모서리로 그린다 —
 * RN Android도 원호였으니 RN Android와는 같다.
 */
object Radius {
    val none = 0.dp
    val sm = 4.dp
    val md = 8.dp
    val lg = 12.dp
    val xl = 16.dp
    val xxl = 24.dp
    val full = 9999.dp // Compose가 짧은 변의 절반으로 잘라 캡슐이 된다
    fun shape(r: Dp) = RoundedCornerShape(r)
}

/** 하단 탭 inset (`BottomTabInset`) */
val BottomTabInset = 50.dp

/** RN `StyleSheet.hairlineWidth` = 물리 1px */
@Composable @ReadOnlyComposable
fun hairline(): Dp = (1f / LocalDensity.current.density).dp

/**
 * `Elevation.level1` — GlassButtonFallback 전용. RN shadowRadius 4 · y 1 · 검정 8%.
 * ponytail: blur 반경 환산(CALayer ↔ Android BlurMaskFilter)은 눈대중 4dp, 픽셀 비교에서 어긋나면 여기 한 곳만 고친다.
 */
fun Modifier.elevationLevel1(shape: Shape) =
    dropShadow(shape, Shadow(radius = 4.dp, color = Color.Black, offset = DpOffset(0.dp, 1.dp), alpha = 0.08f))

/**
 * iOS 가로 안전 영역 — iPhone 17 Pro를 눕히면 좌우가 62씩 비고(Dynamic Island·둥근 모서리) 가로 화면은 그 안에 그린다.
 * Android는 컷아웃이 없거나 한쪽뿐이라 화면 끝까지 그려 드래프트·커스텀 카드가 iOS보다 25% 커지고 버튼이 모서리에 붙었다.
 * 가로 전용 화면은 좌우를 이만큼 비운다(시스템 인셋이 더 크면 그것).
 */
private val IosLandscapeSide = 62.dp

@Composable
fun Modifier.iosLandscapeSides(): Modifier {
    val dir = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    return padding(
        start = maxOf(safe.calculateStartPadding(dir), IosLandscapeSide),
        end = maxOf(safe.calculateEndPadding(dir), IosLandscapeSide),
    )
}
