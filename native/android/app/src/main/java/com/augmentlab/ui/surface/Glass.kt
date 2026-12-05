package com.augmentlab.ui.surface

import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawWithContent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.Sf
import androidx.compose.ui.text.font.FontWeight
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import com.augmentlab.ui.design.ios
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.IconRef
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.ProvidePalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.surfaceBackground

// RN `glass-surface.tsx`·`glass-button(-fallback).tsx`. spec design-system §2.2~2.4, android-mapping §4.
// Android 기준 디자인은 iOS 26 미만 폴백이다 — 리퀴드글라스가 없다.

/**
 * 표면(RN `GlassSurface` → iOS 26 `glassEffect(.regular)`). 유리 채움 + 테두리 + 클립.
 * [edge]는 iOS 26 미만에서만 의미가 있었다(유리는 늘 테두리가 있다) — 호출측 호환으로 남긴다.
 * [rim] = false: 화면 폭 막대(빌드 상세 헤더)처럼 테두리 선이 보이면 안 되는 면.
 * ponytail: 뒤 배경 블러 없음 — Compose엔 뒤를 흐리는 기본 API가 없다(RenderEffect는 자기 내용만 흐린다).
 *   필요해지면 Haze 같은 라이브러리가 있어야 한다(의존성 추가 = 사용자 합의).
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    edge: Boolean = false,
    rim: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPalette.current
    Box(
        (if (rim) modifier.iosGlass(shape, content = true) else modifier.background(p.ios.contentGlassFill, shape)).clip(shape),
        content = content,
    )
}

/**
 * 유리 뒤에 비칠 본문(셸이 탭 화면을 녹화한 레이어). 없거나 Android 12 미만이면 뒤 흐림 없이 불투명 근사색.
 * 녹화 대상(탭 화면) 바깥 — 탭바·팝업 창(메뉴) — 에서만 쓴다. 안에서 쓰면 자기 자신을 다시 그린다.
 */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** 녹화한 본문 레이어 + 그 레이어의 화면 위치(유리가 자기 자리만큼 옮겨 비춘다) */
class Backdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** 이 노드가 그리는 것을 [backdrop]에 녹화하고 그대로 그린다 — 위에 뜬 유리가 이것을 흐려 비춘다 */
fun Modifier.backdropSource(backdrop: Backdrop): Modifier =
    onPlaced { backdrop.origin = it.positionOnScreen() }
        .drawWithContent { backdrop.layer.record { this@drawWithContent.drawContent() }; drawLayer(backdrop.layer) }

/** 탭바 유리 뒤 흐림 σ(iOS 라이트 탭바 맞춤 2~4pt) · 메뉴(6pt) · 툴바 검색(2pt, 채도 2.6) */
val TabBarBlur = 3.dp
val MenuBlur = 6.dp
val ToolbarSearchBlur = 2.dp
const val TOOLBAR_SEARCH_SATURATION = 2.6f
private val CircleBlur = 4.dp
private const val CIRCLE_SATURATION = 2f

/** Skia 흐림 반경 → σ: σ = 0.57735·r + 0.5 (RenderEffect.createBlurEffect) */
private fun blurRadiusFor(sigmaPx: Float) = ((sigmaPx - 0.5f) / 0.57735f).coerceAtLeast(0f)

/** [source]의 이 자리 부분을 흐려(채도 [saturation]) [shape] 안에 그린다. 가장자리가 비지 않게 3σ 더 넓게 녹화한다 */
@Composable
private fun Modifier.backdrop(source: Backdrop, shape: Shape, blur: Dp, saturation: Float): Modifier {
    val blurred = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    // 화면 좌표 — 본문 레이어는 화면 (0,0)에서 녹화되고, 메뉴는 다른 창(팝업)이라 창 기준 좌표가 다르다
    return onPlaced { origin = it.positionOnScreen() }.drawBehind {
        val sigma = blur.toPx()
        val m = ceil(sigma * 3)
        val r = blurRadiusFor(sigma)
        blurred.renderEffect = BlurEffect(r, r, TileMode.Clamp)
        blurred.colorFilter = if (saturation != 1f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) }) else null
        blurred.record(IntSize((size.width + m * 2).toInt(), (size.height + m * 2).toInt())) {
            translate(source.origin.x - origin.x + m, source.origin.y - origin.y + m) { drawLayer(source.layer) }
        }
        clipPath(Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }) {
            translate(-m, -m) { drawLayer(blurred) }
        }
    }
}

/**
 * iOS 26 유리 그림자(라이트) — 탭바 둘레를 뒤 복원 화면과 비교: 넓은 층(σ≈20pt, 아래로 8) + 좁은 층(σ≈4pt).
 * Compose 그림자 반경은 σ의 약 1.8배.
 */
private object GlassShadow {
    val WideRadius = 36.dp
    val WideY = 12.dp
    val TightRadius = 7.dp
    val TightY = 4.dp
    const val TIGHT_RATIO = 0.75f
}

/** 유리 넓은 그림자 한 겹 — σ≈19.5 · 아래 10(원 버튼·툴바 검색 캡슐 3x 캡처 맞춤). 탭바처럼 좁은 층은 없다 */
private val SoftShadowRadius = 35.dp
private val SoftShadowY = 10.dp

fun Modifier.glassSoftShadow(shape: Shape, alpha: Float): Modifier =
    if (alpha > 0f) dropShadow(shape, Shadow(SoftShadowRadius, Color.Black, offset = DpOffset(0.dp, SoftShadowY), alpha = alpha)) else this

/** iOS 26 유리 테두리 — 3x 캡처에서 2px(0.67pt) */
private val GlassRim = 0.75.dp

/**
 * iOS 26 리퀴드 글라스 근사(탭바·내비 바 버튼·메뉴·검색창). 채움 + 위가 밝은 테두리 + 라이트만 그림자.
 * [backdrop] σ를 주면 [LocalBackdrop]을 흐려 비추고 반투명 [backdropFill]을 얹는다(Android 12+). 아니면 불투명 근사색.
 * ponytail: 가장자리 굴절(렌즈)은 없다.
 */
@Composable
fun Modifier.iosGlass(
    shape: Shape, fill: Color? = null, content: Boolean = false,
    backdrop: Dp = 0.dp, backdropFill: Color? = null, saturation: Float = 1f, shadow: Boolean = true,
): Modifier {
    val s = LocalPalette.current.ios
    val layer = LocalBackdrop.current.takeIf { backdrop > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
    return this
        .then(
            if (shadow && s.glassShadowAlpha > 0f) Modifier
                .dropShadow(shape, Shadow(radius = GlassShadow.WideRadius, color = Color.Black, offset = DpOffset(0.dp, GlassShadow.WideY), alpha = s.glassShadowAlpha))
                .dropShadow(shape, Shadow(radius = GlassShadow.TightRadius, color = Color.Black, offset = DpOffset(0.dp, GlassShadow.TightY), alpha = s.glassShadowAlpha * GlassShadow.TIGHT_RATIO))
            else Modifier,
        )
        .then(if (layer != null) Modifier.backdrop(layer, shape, backdrop, saturation) else Modifier)
        .background(if (layer != null) backdropFill ?: s.glassBackdropFill else fill ?: if (content) s.contentGlassFill else s.glassFill, shape)
        .then(
            if (content) Modifier.border(ContentRim, s.contentGlassRim, shape)
            else Modifier.border(GlassRim, Brush.verticalGradient(listOf(s.glassRimTop, s.glassRimBottom)), shape),
        )
}

/** 화면 안 유리 테두리 — 1pt 안쪽으로 옅어지는 띠를 고른 색 하나로 */
private val ContentRim = 1.dp

/** iOS 26 내비 바·툴바 원형 유리 버튼 44 — 안에 [content](기호)를 가운데 둔다 */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier, enabled: Boolean = true, inContent: Boolean = false,
    /** 헤더 밑으로 스크롤되는 본문을 비춘다 — 부르는 쪽이 그 본문만 녹화한 [LocalBackdrop]을 줘야 한다(자기를 녹화하면 무한 반복) */
    backdrop: Boolean = false,
    content: @Composable () -> Unit,
) {
    val s = LocalPalette.current.ios
    Box(
        modifier
            .size(CircleSize)
            .glassSoftShadow(CircleShape, s.circleShadowAlpha)
            .iosGlass(
                CircleShape, content = inContent, shadow = false,
                backdrop = if (backdrop) CircleBlur else 0.dp, backdropFill = s.circleBackdropFill, saturation = CIRCLE_SATURATION,
            )
            .clip(CircleShape)
            .pressable(PressedOpacity.TILE, enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** 아이콘 전용 원 지름 — iOS 네이티브 glass 버튼과 같다 */
private val CircleSize = 44.dp
/** SF 18pt에 해당하는 MCI 크기(글리프로 옮기지 않은 기호) */
private val IconSize = 22.dp

/** iOS `GlassButton`이 쓰는 SF 18pt 기호 → 같은 크기로 다시 그린 글리프 */
private fun glyphOf(icon: IconRef?): Glyph? = when (icon) {
    Sf("xmark") -> Glyph.Close
    Sf("list.bullet") -> Glyph.ListBullet
    Sf("checkmark") -> Glyph.Checkmark
    Sf("slider.horizontal.3") -> Glyph.Sliders
    else -> null
}

/**
 * 버튼(RN `GlassButton` → iOS 26 `glassEffect` 원 44). 기호는 SF 18pt 크기, 시스템 라벨색.
 * - [tint]: 기호를 accent로(iOS `tint:`) — 원은 그대로 유리다
 * - [destructive]: `status.danger` 기호
 * [label]이 있으면 `.buttonStyle(.glass)` 캡슐(글자 16 medium).
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: IconRef? = null,
    tint: Boolean = false,
    destructive: Boolean = false,
    contentDescription: String? = null,
) {
    val p = LocalPalette.current
    val color = when {
        tint -> p.accent.default
        destructive -> p.status.danger
        else -> p.ios.label
    }
    if (label == null) {
        GlassCircleButton(onClick, contentDescription.orEmpty(), modifier, inContent = true) {
            val g = glyphOf(icon)
            if (g != null) GlyphIcon(g, color) else if (icon != null) Icon(icon, IconSize, tint = color)
        }
        return
    }
    Row(
        modifier
            .iosGlass(CircleShape, content = true)
            .clip(CircleShape)
            .pressable(PressedOpacity.TILE, onClick = onClick)
            .semantics { contentDescription?.let { this.contentDescription = it } }
            .padding(horizontal = Spacing.three, vertical = Spacing.two),
        horizontalArrangement = Arrangement.spacedBy(Spacing.one + Spacing.half, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        glyphOf(icon)?.let { GlyphIcon(it, color) } ?: icon?.let { Icon(it, IconSize, tint = color) }
        Text(label, color = color, style = rnText(LABEL_TEXT, LABEL_LINE, FontWeight.Medium))
    }
}

private const val LABEL_TEXT = 16f
private const val LABEL_LINE = 21f

@Preview(name = "다크")
@Composable
private fun GlassDarkPreview() = ProvidePalette(dark = true) { GlassSamples() }

@Preview(name = "라이트")
@Composable
private fun GlassLightPreview() = ProvidePalette(dark = false) { GlassSamples() }

@Composable
private fun GlassSamples() {
    Column(Modifier.surfaceBackground().padding(Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.three)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.double)) {
            GlassButton({}, icon = Mci("close"), contentDescription = "닫기")
            GlassButton({}, icon = Mci("format-list-bulleted"), contentDescription = "픽 현황")
            GlassButton({}, icon = Mci("check"), tint = true, contentDescription = "완료")
            GlassButton({}, icon = Mci("trash-can-outline"), destructive = true, contentDescription = "삭제")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.double)) {
            GlassButton({}, label = "건너뛰기")
            GlassButton({}, label = "완료", icon = Mci("check"), tint = true)
        }
        GlassSurface(shape = RoundedCornerShape(Radius.lg), edge = true) {
            Text("GlassSurface edge", Modifier.padding(Spacing.two), style = rnText(TypeStyle.Caption))
        }
    }
}
