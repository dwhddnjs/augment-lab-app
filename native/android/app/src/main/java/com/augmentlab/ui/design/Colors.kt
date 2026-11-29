package com.augmentlab.ui.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.Tier
import com.augmentlab.core.design.Rgba

// RN `src/constants/theme.ts`를 그대로 옮긴 토큰. UI 코드는 hex·숫자를 직접 쓰지 않고 이것만 쓴다.
// 값의 정답지: docs/migration/spec/design-system.md §1

/** 토큰 문자열("#RRGGBB" / "#RRGGBBAA" / "rgba(...)") → Color. 오타는 개발 중에 바로 터지게 한다. */
fun String.toColor(): Color {
    val c = requireNotNull(Rgba.parse(this)) { "잘못된 색 토큰: $this" }
    return Color(c.r, c.g, c.b, c.a)
}

/** RN처럼 hex 뒤에 알파 2자리를 붙인다: `HeadlinerColors.getValue("kda").alpha(StageAlpha.glow)` */
fun String.alpha(alpha: String): Color = (this + alpha).toColor()

/** 테마 팔레트 (`Theme.dark` / `Theme.light`) */
@Immutable
data class Palette(
    val isDark: Boolean,
    val surface: Surface,
    val text: Text,
    val border: Border,
    val accent: Accent,
    val status: Status,
    val glassFill: Color,
) {
    data class Surface(val base: Color, val raised: Color, val sunken: Color, val overlay: Color)
    data class Text(val primary: Color, val secondary: Color, val tertiary: Color, val disabled: Color, val inverse: Color, val onAccent: Color)
    data class Border(val default: Color, val subtle: Color, val strong: Color)
    data class Accent(val default: Color, val subtle: Color, val onAccent: Color)
    data class Status(val danger: Color, val dangerSubtle: Color)

    companion object {
        fun of(dark: Boolean) = if (dark) Dark else Light

        val Dark = Palette(
            isDark = true,
            surface = Surface("#0E0F12".toColor(), "#16181C".toColor(), "#0A0B0D".toColor(), "rgba(0,0,0,0.6)".toColor()),
            text = Text("#F2F4F7".toColor(), "#B0B4BA".toColor(), "#7A7F87".toColor(), "#4A4E55".toColor(), "#0E0F12".toColor(), "#04231A".toColor()),
            border = Border("#26292F".toColor(), "#1B1E22".toColor(), "#3A3F47".toColor()),
            accent = Accent("#00E994".toColor(), "rgba(0,233,148,0.14)".toColor(), "#04231A".toColor()),
            status = Status("#F26D6D".toColor(), "rgba(242,109,109,0.16)".toColor()),
            glassFill = "rgba(255,255,255,0.06)".toColor(),
        )

        val Light = Palette(
            isDark = false,
            surface = Surface("#F2F2F7".toColor(), "#FFFFFF".toColor(), "#E5E5EA".toColor(), "rgba(15,17,21,0.45)".toColor()),
            text = Text("#0E0F12".toColor(), "#5A6068".toColor(), "#878D96".toColor(), "#B4B8BE".toColor(), "#FAFBFC".toColor(), "#04231A".toColor()),
            border = Border("#D7DAE0".toColor(), "#E6E8EC".toColor(), "#B4B8BE".toColor()),
            accent = Accent("#18A368".toColor(), "rgba(24,163,104,0.12)".toColor(), "#04231A".toColor()),
            status = Status("#D0463F".toColor(), "rgba(208,70,63,0.16)".toColor()),
            glassFill = "rgba(255,255,255,0.45)".toColor(),
        )
    }
}

/** 현재 모드 팔레트. 루트(A-06a)에서 [ProvidePalette]로 넣는다. */
val LocalPalette = staticCompositionLocalOf { Palette.Dark }

/**
 * 하위에 팔레트를 넣고, RN `ThemedText` 기본값(색 text.primary · body 16/24/500)을 `Text`의 기본으로 깐다.
 * 다이얼로그·시트는 창이 달라도 CompositionLocal이 이어지므로 다시 걸 필요가 없다.
 */
@Composable
fun ProvidePalette(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val p = Palette.of(dark)
    CompositionLocalProvider(
        LocalPalette provides p,
        LocalContentColor provides p.text.primary,
        LocalTextStyle provides rnText(),
        content = content,
    )
}

/** 증강 희귀도 색 (`AugmentRarityColors` / `...Light`). **카드 아트 위에서는 항상 dark**를 쓴다(spec §7). */
object RarityColors {
    fun hex(r: Rarity, dark: Boolean) = when (r) {
        Rarity.Silver -> if (dark) "#B5B6B5" else "#848484"
        Rarity.Gold -> if (dark) "#D0AE80" else "#9C7A58"
        Rarity.Prismatic -> if (dark) "#B592D6" else "#976ED3"
    }
    fun color(r: Rarity, dark: Boolean) = hex(r, dark).toColor()

    /** 아이콘을 못 받았을 때의 대체 글리프 (MCI) */
    fun glyph(r: Rarity) = when (r) {
        Rarity.Silver -> "shield"
        Rarity.Gold -> "star"
        Rarity.Prismatic -> "shimmer"
    }
}

/** 챔피언 티어 색 (`TierColors`) — S는 프리즘, B는 실버와 같은 값 */
object TierColors {
    fun hex(t: Tier, dark: Boolean) = when (t) {
        Tier.S -> if (dark) "#B592D6" else "#976ED3"
        Tier.A -> if (dark) "#E8B339" else "#AD821F"
        Tier.B -> if (dark) "#B5B6B5" else "#848484"
        Tier.C -> if (dark) "#C08C5C" else "#8A5F33"
        Tier.D -> if (dark) "#767D87" else "#5C626A"
    }
    fun color(t: Tier, dark: Boolean) = hex(t, dark).toColor()

    /** 그라데이션 알파 (`TierGradientAlpha`): 가장자리 10% · 가운데 65% · 테두리 40% */
    const val EDGE = "1A"
    const val CENTER = "A6"
    const val BORDER = "66"
}

/** 아트 위의 고정 어두운 톤 (두 모드 공통) */
object HeroOverlay {
    val scrimDark = listOf("rgba(8,9,11,0)", "rgba(8,9,11,0.55)", "rgba(8,9,11,0.85)", "rgba(8,9,11,0.96)").map { it.toColor() }
    val scrimCorner = listOf("rgba(8,9,11,0.6)", "rgba(8,9,11,0.25)", "rgba(8,9,11,0)").map { it.toColor() }
    val cardBase = "#0A0B0D".toColor()
    val tileBg = "rgba(0,0,0,0.45)".toColor()
    val tileBorder = "rgba(255,255,255,0.14)".toColor()
    val textPrimary = "#F2F4F7".toColor()
    val textSecondary = "#B5BAC1".toColor()
}

/** 증강 카드 색 (`AugmentCardColors`) */
object AugmentCardColors {
    /** 설명 속 골드 수치 */
    val amount = "#E8B339".toColor()

    /** 라이트: 색 그림자 (hex + 알파 4D) */
    const val LIGHT_SHADOW_ALPHA = "4D"
    fun lightShadowHex(r: Rarity) = when (r) {
        Rarity.Silver -> "#3E434B"
        Rarity.Gold -> "#6B4423"
        Rarity.Prismatic -> "#5B47C2"
    }

    /** 다크: 글로우 (색, 안쪽 알파, 바깥 알파) */
    data class Glow(val hex: String, val inner: String, val outer: String)
    fun darkGlow(r: Rarity) = when (r) {
        Rarity.Silver -> Glow("#D5D8DE", "14", "1A")
        Rarity.Gold -> Glow("#E9CFAF", "2B", "2B")
        Rarity.Prismatic -> Glow("#BCACFF", "40", "61")
    }
}

/** 헤드라이너 고유색 — 무대 조명이라 두 모드 공통. 키 = 헤드라이너 id */
val HeadlinerColors: Map<String, String> = mapOf(
    "kda" to "#E83850", "pentakill" to "#D4AF6A", "heartsteel" to "#B4EE7A", "true-damage" to "#2DD4BF",
    "disco" to "#B58CFF", "cafe-cuties" to "#FF6A84", "bees" to "#FFC23D", "command-line" to "#FF8A3D",
    "worlds" to "#3D7DFF", "arcade" to "#E040B0", "debonair" to "#7CC24A", "la-ilusion" to "#D8B85A", "maestro" to "#E04A22",
)

/** 헤드라이너 무대 알파 (`StageAlpha`) */
object StageAlpha {
    const val LIGHT = "73"
    const val WASH = "47"
    const val EDGE = "66"
    const val GLOW = "4D"
}

/** 마크 텍스트 색 (`StatTextColors`) — 키 k·ad·ap·as·hp·sv */
object StatTextColors {
    val darkHex = mapOf("k" to "#C2C59B", "ad" to "#EC8D34", "ap" to "#786CFF", "as" to "#FFE78C", "hp" to "#21995C", "sv" to "#DC4460")
    val lightHex = mapOf("k" to "#6E7142", "ad" to "#AA5A10", "ap" to "#5E50FF", "as" to "#876B00", "hp" to "#1B7E4C", "sv" to "#D52042")
    fun color(key: String, dark: Boolean): Color? = (if (dark) darkHex else lightHex)[key]?.toColor()
}

/** 펜타킬 스킬 카드 색 (두 모드 공통). 키 e·s·h·b는 마크 텍스트(empower·spell·heal·shield) */
object SkillCardColors {
    val portraitRing = "#EBD7B4".toColor()
    val swirl = "#8F6F4C".toColor()
    val body = "#AEB4BD".toColor()
    val key = "#D9A441".toColor()
    val empower = "#E0709A".toColor()
    val spell = "#E2AE4C".toColor()
    val heal = "#7FCB74".toColor()
    val shield = "#5FBBD0".toColor()
    fun mark(key: String): Color? = when (key) {
        "e" -> empower
        "s" -> spell
        "h" -> heal
        "b" -> shield
        else -> null
    }
}

object Brand {
    val splashBg = "#0E0F12".toColor()
}
