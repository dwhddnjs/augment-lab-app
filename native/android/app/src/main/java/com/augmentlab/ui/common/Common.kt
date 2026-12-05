package com.augmentlab.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.augmentlab.core.data.Tier
import com.augmentlab.ui.design.IconRef
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.ProvidePalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TierColors
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.alpha
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.delay
import com.augmentlab.ui.surface.blurBehind
import com.augmentlab.ui.surface.bandLuminance
import com.augmentlab.ui.surface.Backdrop
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState

/**
 * 섹션 헤더 오른쪽 "전체 보기 >" 링크 (RN `more-link.tsx`) — 홈의 최근 빌드·지금 S티어.
 * label 토큰 accent + chevron 12, gap 2. 눌림 표시 없음(RN `Pressable` 기본).
 * RN hitSlop 8 자리: Compose가 48dp보다 작은 클릭 영역을 알아서 넓혀 준다(높이 20 → 48).
 */
@Composable
fun MoreLink(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = LocalPalette.current.accent.default
    Row(
        modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(Spacing.half),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = rnText(TypeStyle.Label), color = accent)
        // iOS: chevron 그림을 12×12 칸에 맞춰 넣는다 — 글리프는 칸 가운데 6.3×11.6
        Box(Modifier.size(CHEVRON), contentAlignment = Alignment.Center) { GlyphIcon(Glyph.LinkChevron, accent) }
    }
}

/** label 타이포(14) 글자 높이에 맞춘 chevron */
private val CHEVRON = 12.dp

/**
 * 설정 리스트 행 (RN `settings-row.tsx` → iOS 26 insetGrouped 행) — 왼쪽 아이콘 + 라벨(+설명) + 오른쪽 값·chevron.
 * 마이페이지·데이터 관리. [onClick]이 없으면 눌리지 않는 정적 행(chevron도 없다). 있으면 **행 전체**가 눌린다(I-41-04).
 * 둥근 카드·구분선은 [IosSection]·[IosSeparator] 몫. 글자는 iOS 시스템 라벨색(값·설명·chevron 포함, I-41-04).
 *
 * @param labelColor 위험 동작(초기화)용. 없으면 기본 라벨색
 */
@Composable
fun SettingsRow(
    label: String,
    icon: IconRef,
    iconColor: Color,
    modifier: Modifier = Modifier,
    value: String? = null,
    description: String? = null,
    labelColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val text = LocalPalette.current.ios.label
    IosRow(
        modifier.then(if (onClick != null) Modifier.pressable(PressedOpacity.ROW, onClick = onClick) else Modifier),
        icon = { Icon(icon, ROW_ICON, tint = iconColor) },
    ) {
        // 설명 줄 간격 18(영어 두 줄 기준선 3x 캡처). 18 줄 상자가 VStack 간격 2를 품는다 — 한 줄 행 높이는 그대로
        Column(Modifier.weight(1f)) {
            // 설명이 붙으면 iOS 제목이 0.5 낮다(3x 캡처: 영어 0.7 · 한국어 0.3 높았다) — 그리기만 내린다
            Text(
                label, if (description.isNullOrEmpty()) Modifier else Modifier.offset(y = ROW_TITLE_DROP),
                style = rnText(IosList.ROW, IosList.ROW_LINE, FontWeight.Normal), color = labelColor ?: text,
            )
            if (!description.isNullOrEmpty()) Text(description, style = rnText(IosList.NOTE, IosList.ROW_NOTE_LINE, FontWeight.Normal), color = text)
        }
        // iOS `HStack(spacing: 12) { … VStack; Spacer(); … }` — Spacer 최소 8에 간격 12가 한 번 더 붙어 글자 칸이 20 좁다(영어 "Restore" 설명 줄바꿈)
        Spacer(Modifier.width(Spacing.two))
        if (!value.isNullOrEmpty()) Text(value, style = rnText(IosList.ROW, IosList.ROW_LINE, FontWeight.Normal), color = text)
        if (onClick != null) IosRowChevron()
    }
}

/** iOS 설정 행 아이콘 — SF 17pt를 26 칸 가운데에. MCI 글리프는 여백이 있어 조금 크게 그린다. */
private val ROW_ICON = 21.dp
private val ROW_TITLE_DROP = 0.5.dp

/** 한 글자라 넓혀야 바탕 폭에 비해 덜 허전하다 — 큰 배너일수록 더 넓힌다(heading 2 · label 1). */
private fun tracking(type: TypeStyle) = if (type == TypeStyle.Heading) 2f else 1f

/**
 * 티어 표시 (RN `tier-mark.tsx`) — 등급색을 좌우로 흘려 가운데만 진하게 남긴 바탕(1A→A6→1A) + 반투명 등급색 테두리 1(66) + 등급 글자 800.
 * 글자는 흰색(text.primary) — 같은 등급색을 얹으면 대비가 1.4:1이라 C·D에서 글자가 사라진다.
 * 크기는 [modifier], 모양은 [shape](목록 배너는 `Radius.shape(Radius.full)` 캡슐, 상세 배지는 사각).
 *
 * @param type 글자 크기 — 목록 배너 [TypeStyle.Heading], 상세 배지 [TypeStyle.Label]
 */
@Composable
fun TierMark(tier: Tier, type: TypeStyle, shape: Shape, modifier: Modifier = Modifier) {
    val hex = TierColors.hex(tier, LocalPalette.current.isDark)
    val edge = hex.alpha(TierColors.EDGE)
    val track = tracking(type)
    Box(
        modifier
            .background(Brush.horizontalGradient(listOf(edge, hex.alpha(TierColors.CENTER), edge)), shape)
            .border(1.dp, hex.alpha(TierColors.BORDER), shape),
        contentAlignment = Alignment.Center,
    ) {
        // RN iOS는 자간을 글자 **뒤**에만 붙여(마지막 글자 포함) 한 글자가 자간 절반만큼 왼쪽에 놓인다.
        // Android는 앞뒤 반씩이라 가운데 — RN 자리에 맞추려 절반 당긴다.
        Text(
            tier.name,
            Modifier.offset(x = (-track / 2).dp),
            style = rnText(type).copy(fontWeight = FontWeight.ExtraBold, letterSpacing = track.sp),
            color = LocalPalette.current.text.primary,
        )
    }
}

@Composable
private fun CommonSamples() {
    val p = LocalPalette.current
    Column(Modifier.background(p.surface.base).padding(Spacing.three), verticalArrangement = Arrangement.spacedBy(Spacing.three)) {
        MoreLink("전체 보기") {}
        Column(Modifier.background(p.surface.raised, Radius.shape(Radius.lg))) {
            SettingsRow("테마", Sf("circle.lefthalf.filled"), p.accent.default, value = "시스템", onClick = {})
            SettingsRow("앱 버전", Sf("info.circle"), p.accent.default, value = "2.0.0")
            SettingsRow("초기화", Sf("trash"), p.status.danger, description = "저장한 빌드를 모두 지운다", labelColor = p.status.danger, onClick = {})
        }
        Tier.entries.forEach { TierMark(it, TypeStyle.Heading, Radius.shape(Radius.full), Modifier.size(width = 56.dp, height = 36.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
            Tier.entries.forEach { TierMark(it, TypeStyle.Label, Radius.shape(Radius.sm), Modifier.size(28.dp)) }
        }
    }
}

@Preview(name = "공용 다크", heightDp = 640) @Composable private fun CommonDark() = ProvidePalette(dark = true) { CommonSamples() }
@Preview(name = "공용 라이트", heightDp = 640) @Composable private fun CommonLight() = ProvidePalette(dark = false) { CommonSamples() }


// MARK: 시트 헤더(iOS 26 투명 내비 바) — 챔피언 선택·티어 챔피언 시트

/**
 * iOS 26 시트 위 가장자리 효과(라이트 3x 캡처, 두 스크롤 복원): 시트 윗변에서 잰 거리(pt) → 바탕색으로 덮는 세기.
 * ponytail: iOS는 버튼 줄(위 58까지)을 σ2로 살짝 흐리기도 한다 — 흐림은 뺐다.
 */
private val SheetEdge = listOf(
    0f to 0.8f, 28f to 0.84f, 34f to 0.74f, 40f to 0.70f, 46f to 0.62f, 52f to 0.53f, 58f to 0.43f, 64f to 0.40f,
    70f to 0.29f, 76f to 0.17f, 82f to 0.10f, 88f to 0.06f, 94f to 0.03f, 100f to 0.02f, 108f to 0f,
)
private val SheetEdgeHeight = SheetEdge.last().first.dp
/** 큰 제목이 이만큼(제목 높이 비율) 올라가면 작은 제목이 나타나기 시작한다 — 셸 헤더와 같다 */
private const val INLINE_FROM = 0.85f
private const val INLINE_TITLE = 17f
private const val INLINE_TITLE_LINE = 22f

/** 라이트에서 헤더 밑 본문이 어두울 때(iOS 26 적응, 3x 캡처): 바탕색으로 덮지 않고 검게 누른다 */
private val SheetEdgeDim = listOf(
    0f to 0.30f, 12f to 0.34f, 20f to 0.28f, 28f to 0.25f, 34f to 0.23f, 40f to 0.21f, 46f to 0.20f, 52f to 0.16f,
    58f to 0.115f, 64f to 0.11f, 70f to 0.085f, 76f to 0.045f, 82f to 0.03f, 94f to 0.01f, 108f to 0f,
)
/** 버튼 줄(윗변 아래 58까지)은 σ2로 흐리고 그 아래 12에 걸쳐 흐림이 사라진다(라이트·다크 두 스크롤 복원 맞춤) */
private val SheetBlur = 2.dp
private val SheetBlurHold = 58.dp
private val SheetBlurFade = 12.dp
/** 헤더 밑 본문 평균 밝기가 이보다 낮으면 어두운 쪽으로, [LIGHT_ABOVE]보다 높으면 밝은 쪽으로(iOS 캡처: 0.43에서 어둡게, 0.61에서 밝게) */
private const val DARK_BELOW = 0.5f
private const val LIGHT_ABOVE = 0.56f
private const val PROBE_MS = 120L
private const val ADAPT_MS = 250

private fun edgeBrush(profile: List<Pair<Float, Float>>, color: Color) =
    Brush.verticalGradient(*profile.map { (d, a) -> d / SheetEdgeHeight.value to color.copy(alpha = a) }.toTypedArray())

/**
 * 시트 맨 위에 깐다. [shown] 0…1 = 큰 제목이 올라간 정도 — 쉬고 있을 땐 덮을 본문이 없어 보이지 않는다.
 * [darkness] 0…1 = 헤더 밑 본문이 어두운 정도([rememberHeaderDarkness]). [backdrop]은 시트 본문 레이어(버튼 줄 흐림).
 */
@Composable
fun SheetTopEdge(backdrop: Backdrop, shown: () -> Float, darkness: () -> Float) {
    val base = LocalPalette.current.surface.base
    val hold = SheetBlurHold / (SheetBlurHold + SheetBlurFade)
    Box(
        Modifier.fillMaxWidth().height(SheetBlurHold + SheetBlurFade)
            .graphicsLayer { alpha = shown(); compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(0f to Color.Black, hold to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            }
            .blurBehind(backdrop, SheetBlur),
    )
    Box(Modifier.fillMaxWidth().height(SheetEdgeHeight).graphicsLayer { alpha = shown() * (1f - darkness()) }.background(edgeBrush(SheetEdge, base)))
    Box(Modifier.fillMaxWidth().height(SheetEdgeHeight).graphicsLayer { alpha = shown() * darkness() }.background(edgeBrush(SheetEdgeDim, Color.Black)))
}

/**
 * iOS 26 라이트: 내비 바 밑 본문이 어두우면 가장자리 효과·제목·유리 원이 어두운 본문용으로 바뀐다. 0…1(애니메이션).
 * [backdrop] 레이어에서 세로 [top]부터 [height] 띠의 밝기를 [key]가 바뀔 때마다(최대 [PROBE_MS]마다) 잰다. 다크는 늘 0.
 */
@Composable
fun rememberHeaderDarkness(backdrop: Backdrop, top: Dp, height: Dp, key: () -> Any): Float {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val probe = rememberGraphicsLayer()
    var dark by remember { mutableStateOf(false) }
    LaunchedEffect(backdrop, p.isDark) {
        if (p.isDark) {
            dark = false
            return@LaunchedEffect
        }
        snapshotFlow { key() }.conflate().collect {
            delay(PROBE_MS) // 새 위치가 한 번 그려진 뒤에 잰다
            val l = backdrop.bandLuminance(probe, density, with(density) { top.toPx() }, with(density) { height.toPx() })
            dark = if (dark) l < LIGHT_ABOVE else l < DARK_BELOW
        }
    }
    return animateFloatAsState(if (dark) 1f else 0f, tween(ADAPT_MS), label = "headerDarkness").value
}

/** 시트 내비 바 가운데 작은 제목(17 semibold) — 큰 제목이 거의 다 올라가면([INLINE_FROM]) 나타난다. 밑이 어두우면 흰색 */
@Composable
fun SheetInlineTitle(title: String, progress: () -> Float, darkness: Float, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Text(
        title, modifier.graphicsLayer { alpha = ((progress() - INLINE_FROM) / (1f - INLINE_FROM)).coerceIn(0f, 1f) },
        color = lerp(p.text.primary, p.ios.titleOverDark, darkness), maxLines = 1, style = rnText(INLINE_TITLE, INLINE_TITLE_LINE, FontWeight.SemiBold),
    )
}
