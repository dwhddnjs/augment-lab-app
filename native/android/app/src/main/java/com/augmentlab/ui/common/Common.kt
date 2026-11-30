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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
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
        Icon(Sf("chevron.right"), CHEVRON, tint = accent)
    }
}

/** label 타이포(14) 글자 높이에 맞춘 chevron */
private val CHEVRON = 12.dp

// SettingsRow — RN은 @expo/ui SwiftUI 리스트 행이라 iOS 시스템 글자(본문 17 · footnote 13)를 쓴다.
private const val ROW_TEXT = 17f
private const val ROW_LINE = 22f
private const val NOTE_TEXT = 13f
private const val NOTE_LINE = 18f
private val ROW_ICON = 17.dp
private val ROW_ICON_FRAME = 26.dp
private val ROW_CHEVRON = 13.dp

/**
 * 설정 리스트 행 (RN `settings-row.tsx`) — 왼쪽 아이콘 + 라벨(+설명) + 오른쪽 값·chevron. 마이페이지·커스텀 설정 서랍.
 * [onClick]이 없으면 눌리지 않는 정적 행(chevron도 없다). 있으면 **행 전체**가 눌린다(I-41-04 — 메뉴를 붙일 때도 행 전체).
 * 둥근 그룹 카드·행 배경·구분선은 호출측 몫(android-mapping §5 insetGrouped).
 *
 * 값·설명·chevron은 기본 글자색이다 — RN은 `secondaryLabel`을 넘겼지만 색 이름 변환에 실패해 실제로는 기본색으로 그려졌다(I-41-04).
 *
 * @param labelColor 위험 동작(초기화)용. 없으면 기본 글자색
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
    val primary = LocalPalette.current.text.primary
    Row(
        modifier
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.three, vertical = Spacing.double),
        horizontalArrangement = Arrangement.spacedBy(Spacing.double),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(ROW_ICON_FRAME), contentAlignment = Alignment.Center) { Icon(icon, ROW_ICON, tint = iconColor) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
            Text(label, style = rnText(ROW_TEXT, ROW_LINE, FontWeight.Normal), color = labelColor ?: primary)
            if (!description.isNullOrEmpty()) Text(description, style = rnText(NOTE_TEXT, NOTE_LINE, FontWeight.Normal), color = primary)
        }
        if (!value.isNullOrEmpty()) Text(value, style = rnText(ROW_TEXT, ROW_LINE, FontWeight.Normal), color = primary)
        if (onClick != null) Icon(Sf("chevron.right"), ROW_CHEVRON, tint = primary)
    }
}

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
