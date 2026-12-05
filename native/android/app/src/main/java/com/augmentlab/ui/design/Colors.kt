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
    /** 배너 위 유리 버튼(빌드 상세 뒤로·삭제) — 흐린 배너 위 옅은 흰 막 + 위가 밝은 테두리 */
    val glassTint = "rgba(255,255,255,0.08)".toColor()
    val glassRimTop = "rgba(255,255,255,0.26)".toColor()
    val glassRimBottom = "rgba(255,255,255,0.08)".toColor()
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

/**
 * iOS 26 시스템 UI 색 — iOS 앱(SwiftUI 기본 탭바·내비 바·insetGrouped 리스트·알림)을 똑같이 그리려고
 * iOS 시뮬레이터 3x 캡처에서 잰 값(2026-12-05). 유리는 흐림 대신 채움색으로 근사한다.
 */
@Immutable
data class IosSystem(
    /** 리스트 행 글자·chevron (`UIColor.label`) */
    val label: Color,
    /** 리스트 머리글·꼬리글 (`secondaryLabel`) */
    val secondaryLabel: Color,
    /** 리스트 구분선 */
    val separator: Color,
    /** 유리 채움·테두리(위→아래)·그림자 알파. [glassBackdropFill]은 뒤 본문을 흐려 비출 때의 반투명 채움(탭바 — 탭바를 숨긴 원본과 픽셀 회귀, 투과 다크 0.11·라이트 0.08) */
    val glassFill: Color,
    val glassBackdropFill: Color,
    /** 메뉴 유리를 뒤 흐림(σ6) 위에 얹을 때의 반투명 채움 · 툴바 검색 캡슐(σ2·채도 2.6) */
    val menuBackdropFill: Color,
    val searchBackdropFill: Color,
    /** 원 버튼 44를 본문 위 흐림(σ4·채도 2) 위에 얹을 때 — 시트 스크롤 캡처 맞춤(렌즈 굴절은 빼고 평균) */
    val circleBackdropFill: Color,
    /** 라이트 시트에서 헤더 밑 본문이 어두울 때(iOS 26 적응) — 원 버튼 유리가 회색으로, 작은 제목은 흰색으로 바뀐다 */
    val circleFillOverDark: Color,
    val titleOverDark: Color,
    /** 유리 막대·원 테두리 위→아래. 다크는 iOS처럼 네 변이 같은 색(1pt 평균 54) */
    val glassRimTop: Color,
    val glassRimBottom: Color,
    val glassShadowAlpha: Float,
    /** 화면 안 유리(GlassSurface, iOS `.glassEffect(.regular)`) 그림자 — 탭바보다 훨씬 옅다 */
    val contentShadowAlpha: Float,
    /** 유리 넓은 그림자 한 겹(σ20·아래 10, 3x 캡처 맞춤) — 원 버튼 44 · 툴바 검색 캡슐 · 메뉴. 다크는 없다 */
    val circleShadowAlpha: Float,
    val searchShadowAlpha: Float,
    val menuShadowAlpha: Float,
    /** 유리 위 기호(+·chevron·X)와 탭 라벨 */
    val glassContent: Color,
    /** 탭바 선택 캡슐·세그먼트 선택 칸 */
    val glassSelected: Color,
    /** 탭바 선택 색 — 유리 위 accent가 생생하게 보정된 값 */
    val tabTint: Color,
    /** 세그먼트 바탕·선택 칸 */
    val segmentTrack: Color,
    val segmentSelected: Color,
    /** 메뉴 패널 바탕 */
    val menuFill: Color,
    /** 툴바 검색 캡슐 바탕 · 돋보기·안내 글자 */
    val searchFill: Color,
    val searchPlaceholder: Color,
    /** 내비 바 검색창(UISearchController, 티어리스트) 바탕·안내 글자 */
    val navSearchFill: Color,
    val navSearchPlaceholder: Color,
    /** 시트 뒤 딤 */
    val sheetScrim: Color,
    /** 알림 뒤 딤 — iOS 다크 실측 48%(알림 전후 같은 화면 비교) */
    val alertScrim: Color,
    /** 알림이 떠 있을 때 탭바 선택 색(iOS tintAdjustmentMode.dimmed — 틴트가 회색이 된다, 딤 걷어낸 값)·나머지 탭 글자(라이트는 검정이 된다) */
    val tabTintDimmed: Color,
    val glassContentDimmed: Color,
    /** 화면 안 유리(`glassEffect(.regular)` — 드래프트 버튼·라운드 pill 등). 테두리가 고르다. 라이트는 드래프트 헤더 실측(251,251,254) */
    val contentGlassFill: Color,
    val contentGlassRim: Color,
    /** 화면 안 유리가 뒤 본문을 비출 때 덮는 반투명 색(아이템 슬롯 트레이 — iOS 칸 사이 틈을 흐림 σ4 + 덮개로 맞춤) */
    val contentGlassBackdropFill: Color,
    /** 딤 위에 뜬 시트(커스텀 챔피언 변경·스탯) 유리 덮개 — 녹화한 본문엔 딤이 없어 딤까지 합친 값(iOS 시트 두 지점 맞춤) */
    val sheetGlassFill: Color,
    /** 그 시트 안 유리 표(스탯) 덮개 — 시트 유리 위에 한 겹 더 얹힌 iOS 값 */
    val sheetTableGlassFill: Color,
    /**
     * 알림 패널·윗테두리·캡슐 버튼, 파괴 동작 글자(시스템 빨강). [alertFill]·[alertButton]은 뒤 흐림이 없을 때의 불투명 근사,
     * [alertGlass]·[alertButtonGlass]는 뒤를 6pt 흐린 위에 얹는 반투명 색(iOS 알림 전후 캡처를 흐림·투명도 모형으로 맞춤).
     */
    val alertGlass: Color,
    /** 알림 패널 바깥 그림자 불투명도(딤 위) */
    val alertShadowAlpha: Float,
    val alertButtonGlass: Color,
    val alertFill: Color,
    val alertRim: Color,
    val alertButton: Color,
    val destructive: Color,
    /** 스위치 꺼짐 트랙 · 손잡이(두 모드 모두 흰색) */
    val switchOff: Color,
    /** 메시지가 있는 알림의 본문(보조 글자) · 제목 — 유리 위 글자라 순색보다 살짝 눌린다(3x 캡처 최빈값) */
    val alertMessage: Color,
    val alertTitle: Color,
    /** 탭 화면 알림의 본문 — iOS 유리 위 글자는 뒤가 밝으면 옅어진다(라이트 데이터 관리 107 · 드래프트 82) */
    val alertMessageShell: Color,
    val switchKnob: Color,
) {
    companion object {
        val Dark = IosSystem(
            label = "#FFFFFF".toColor(), secondaryLabel = "#93939A".toColor(), separator = "#35363A".toColor(),
            glassFill = "#1D1F23".toColor(), glassBackdropFill = "rgba(34,34,41,0.89)".toColor(), menuBackdropFill = "rgba(25,27,29,0.84)".toColor(), searchBackdropFill = "rgba(36,37,39,0.817)".toColor(), circleBackdropFill = "rgba(34,36,40,0.77)".toColor(), circleFillOverDark = "rgba(34,36,40,0.77)".toColor(), titleOverDark = "#FFFFFF".toColor(), glassRimTop = "#34363D".toColor(), glassRimBottom = "#34363D".toColor(), glassShadowAlpha = 0f, contentShadowAlpha = 0.25f, circleShadowAlpha = 0f, searchShadowAlpha = 0f, menuShadowAlpha = 0f,
            glassContent = "#F3F4F8".toColor(), glassSelected = "#3E4044".toColor(), tabTint = "#1FFFB6".toColor(),
            segmentTrack = "#27272D".toColor(), segmentSelected = "#626269".toColor(), menuFill = "#191A1D".toColor(),
            searchFill = "#202125".toColor(), searchPlaceholder = "#9A9AA2".toColor(), navSearchFill = "#2C2D30".toColor(), navSearchPlaceholder = "#9F9FA6".toColor(), sheetScrim = "rgba(0,0,0,0.5)".toColor(),
            alertScrim = "rgba(0,0,0,0.48)".toColor(), tabTintDimmed = "#A9ABB1".toColor(), glassContentDimmed = "#F3F4F8".toColor(),
            contentGlassFill = "#161618".toColor(), contentGlassRim = "#2D2F33".toColor(), contentGlassBackdropFill = "rgba(24,24,26,0.58)".toColor(), sheetGlassFill = "rgba(19,19,20,0.965)".toColor(), sheetTableGlassFill = "rgba(28,29,29,0.99)".toColor(),
            alertGlass = "rgba(23,24,25,0.795)".toColor(), alertShadowAlpha = 0.096f, alertButtonGlass = "rgba(255,255,255,0.107)".toColor(),
            alertFill = "#18191B".toColor(), alertRim = "#414346".toColor(), alertButton = "#343536".toColor(), destructive = "#FF4245".toColor(), switchOff = "#505156".toColor(), alertMessage = "#A1A1A2".toColor(), alertTitle = "#F3F3F3".toColor(), alertMessageShell = "#A1A1A2".toColor(), switchKnob = "#FFFFFF".toColor(),
        )
        val Light = IosSystem(
            label = "#000000".toColor(), secondaryLabel = "#838389".toColor(), separator = "#E3E3E6".toColor(),
            glassFill = "#FAFAFF".toColor(), glassBackdropFill = "rgba(249,248,254,0.92)".toColor(), menuBackdropFill = "rgba(248,249,250,0.845)".toColor(), searchBackdropFill = "rgba(232,233,235,0.718)".toColor(), circleBackdropFill = "rgba(250,250,255,0.89)".toColor(), circleFillOverDark = "rgba(185,190,192,0.95)".toColor(), titleOverDark = "#F2F4F7".toColor(), glassRimTop = "#FFFFFF".toColor(), glassRimBottom = "#FFFFFF".toColor(), glassShadowAlpha = 0.22f, contentShadowAlpha = 0.085f, circleShadowAlpha = 0.107f, searchShadowAlpha = 0.183f, menuShadowAlpha = 0.085f,
            glassContent = "#19191D".toColor(), glassSelected = "#E9E9ED".toColor(), tabTint = "#0C975F".toColor(),
            segmentTrack = "#E3E3E8".toColor(), segmentSelected = "#FFFFFF".toColor(), menuFill = "#FAFAFF".toColor(),
            searchFill = "#FAFAFF".toColor(), searchPlaceholder = "#838389".toColor(), navSearchFill = "#DEDEE5".toColor(), navSearchPlaceholder = "#7D7D84".toColor(), sheetScrim = "rgba(0,0,0,0.2)".toColor(),
            alertScrim = "rgba(0,0,0,0.2)".toColor(), tabTintDimmed = "#A8A8AD".toColor(), glassContentDimmed = "#000000".toColor(),
            contentGlassFill = "#FBFBFE".toColor(), contentGlassRim = "#FFFFFF".toColor(), contentGlassBackdropFill = "rgba(246,245,248,0.68)".toColor(), sheetGlassFill = "rgba(217,218,221,0.865)".toColor(), sheetTableGlassFill = "rgba(206,209,211,0.946)".toColor(),
            alertGlass = "rgba(254,255,255,0.70)".toColor(), alertShadowAlpha = 0.096f, alertButtonGlass = "rgba(8,10,10,0.121)".toColor(),
            alertFill = "#E9EBED".toColor(), alertRim = "#FFFFFF".toColor(), alertButton = "#CDCFD1".toColor(), destructive = "#FF383C".toColor(), switchOff = "#BCBCC1".toColor(), alertMessage = "#525556".toColor(), alertTitle = "#000000".toColor(), alertMessageShell = "#6B6B6C".toColor(), switchKnob = "#FFFFFF".toColor(),
        )
    }
}

val Palette.ios: IosSystem get() = if (isDark) IosSystem.Dark else IosSystem.Light
