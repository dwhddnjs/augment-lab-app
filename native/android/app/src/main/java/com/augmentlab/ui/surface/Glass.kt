package com.augmentlab.ui.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.IconRef
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.ProvidePalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.elevationLevel1
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.surfaceBackground

// RN `glass-surface.tsx`·`glass-button(-fallback).tsx`. spec design-system §2.2~2.4, android-mapping §4.
// Android 기준 디자인은 iOS 26 미만 폴백이다 — 리퀴드글라스가 없다.

/**
 * 표면(RN `GlassSurface`). 단색 `surface.raised` + 클립. [edge]면 hairline `border.default`
 * (밝은 배경 위에서 면이 사라지지 않게 — RN 블러 폴백과 같은 조건).
 * ponytail: 뒤 배경 블러 없음 — Compose엔 뒤를 흐리는 기본 API가 없다(RenderEffect는 자기 내용만 흐린다).
 *   필요해지면 Haze 같은 라이브러리가 있어야 한다(의존성 추가 = 사용자 합의).
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    edge: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPalette.current
    Box(
        modifier
            .clip(shape)
            .background(p.surface.raised, shape)
            .then(if (edge) Modifier.border(hairline(), p.border.default, shape) else Modifier),
        content = content,
    )
}

/** 아이콘 전용 원 지름 — iOS 네이티브 glass 버튼과 같다 */
private val CircleSize = 44.dp
private val IconSize = 22.dp
/** RN `hitSlop={8}` */
private val HitSlop = 8.dp

/**
 * 버튼(RN `GlassButton` → 26 미만 `GlassButtonFallback`). [label]이 없으면 44 원, 있으면 캡슐.
 * - [tint]: 주요 액션 — 채운 accent 배경 + `accent.onAccent` 아이콘(색 값은 쓰지 않고 "강조 여부"만 본다. RN도 같다)
 * - [destructive]: `status.danger` 아이콘
 * - 그 밖: `surface.raised` + hairline `border.subtle`, `text.secondary`
 * 아이콘은 iOS SF 이름을 그대로 넘겨도 된다(`Sf("xmark")` → MCI close).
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
    val background = if (tint) p.accent.default else p.surface.raised
    val content = when {
        tint -> p.accent.onAccent
        destructive -> p.status.danger
        else -> p.text.secondary
    }
    val border = if (tint) Color.Transparent else p.border.subtle
    val shape = CircleShape // Radius.full — 원·캡슐 모두

    // hitSlop: 레이아웃은 그대로 두고 눌리는 영역만 사방 8 넓힌다(Compose는 최소 터치 크기만큼 히트 테스트를 넓힌다).
    val vc = LocalViewConfiguration.current
    val slop = object : ViewConfiguration by vc {
        override val minimumTouchTargetSize = DpSize(CircleSize + HitSlop * 2, CircleSize + HitSlop * 2)
    }
    CompositionLocalProvider(LocalViewConfiguration provides slop) {
        Row(
            modifier
                .pressable(PressedOpacity.TILE, onClick = onClick) // 맨 앞 — RN처럼 배경·그림자까지 함께 흐려진다
                .elevationLevel1(shape)
                .then(if (label == null) Modifier.size(CircleSize) else Modifier)
                .background(background, shape)
                .border(hairline(), border, shape)
                .clip(shape)
                .semantics { contentDescription?.let { this.contentDescription = it } } // 없으면 라벨 글자를 읽는다
                .padding(if (label == null) PaddingValues(0.dp) else PaddingValues(Spacing.three, Spacing.two)),
            horizontalArrangement = Arrangement.spacedBy(Spacing.two, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, IconSize, tint = content)
            if (label != null) Text(label, color = content, style = rnText(TypeStyle.Label))
        }
    }
}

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
