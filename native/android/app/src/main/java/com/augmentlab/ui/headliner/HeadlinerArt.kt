package com.augmentlab.ui.headliner

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.augmentlab.R
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.headliners.StickerId
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.ProvidePalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 헤드라이너 로고 한 벌 (RN `headliners/assets.ts`). 로고별 예외는 여기에만 둔다 — 그리는 쪽은 이 표만 읽는다.
 * @param light 라이트 모드 판 없는 자리(헤더)에 쓸 그림. 없으면 [res] 그대로.
 * @param small 작은 자리(홈 시작 타일·빌드 카드 배지)에 쓸 그림. 없으면 [res] 그대로.
 * @param aspect 판 없이 그릴 때 상자의 가로:세로. 기본 1 — 정사각 상자에 Fit.
 * @param ink 상자 대비 실제 그림(투명 여백·번진 빛 제외) 비율. 정사각 로고는 긴 변, 가로로 긴 K/DA는 높이.
 * @param inkLeft 그린 폭 대비 왼쪽 투명 여백. 없으면 정사각 로고는 (1 - ink) / 2, 가로로 긴 로고는 0.
 */
data class HeadlinerLogoArt(
    @DrawableRes val res: Int,
    @DrawableRes val light: Int? = null,
    @DrawableRes val small: Int? = null,
    val aspect: Float = 1f,
    val ink: Float = 1f,
    val inkLeft: Float? = null,
)

object HeadlinerAssets {
    // 리소스 이름으로 찾지(getIdentifier) 않는다 — release shrinkResources가 코드에서 참조한 것만 남긴다.
    fun logo(id: HeadlinerId): HeadlinerLogoArt = when (id) {
        // K/DA 워드마크: 1000×267, 글로우 여백을 빼면 높이의 73%, 폭의 90%(좌우 5%씩)가 그림.
        HeadlinerId.Kda -> HeadlinerLogoArt(R.drawable.headliners_kda_mark, aspect = 1000f / 267f, ink = 0.73f, inkLeft = 0.05f)
        HeadlinerId.Pentakill -> HeadlinerLogoArt(R.drawable.headliners_pentakill)
        HeadlinerId.Heartsteel -> HeadlinerLogoArt(R.drawable.headliners_heartsteel)
        HeadlinerId.TrueDamage -> HeadlinerLogoArt(R.drawable.headliners_true_damage)
        HeadlinerId.Disco -> HeadlinerLogoArt(R.drawable.headliners_disco)
        HeadlinerId.CafeCuties -> HeadlinerLogoArt(R.drawable.headliners_cafe_cuties)
        HeadlinerId.Bees -> HeadlinerLogoArt(R.drawable.headliners_bees, ink = 0.8f)
        // 라이트: 진한 금색 그림자를 깐 판. small: 번진 빛을 절반쯤 걷어낸 판. 번진 빛 때문에 82%만 그림.
        HeadlinerId.CommandLine -> HeadlinerLogoArt(
            R.drawable.headliners_command_line,
            light = R.drawable.headliners_command_line_light,
            small = R.drawable.headliners_command_line_small,
            ink = 0.82f,
        )
        HeadlinerId.Worlds -> HeadlinerLogoArt(R.drawable.headliners_worlds)
        HeadlinerId.Arcade -> HeadlinerLogoArt(R.drawable.headliners_arcade)
        HeadlinerId.Debonair -> HeadlinerLogoArt(R.drawable.headliners_debonair)
        HeadlinerId.LaIlusion -> HeadlinerLogoArt(R.drawable.headliners_la_ilusion)
        // 마에스트로는 게임에 로고 파일이 없어 위키 배지를 원판째 쓴다 — 어느 모드에서나 보인다.
        HeadlinerId.Maestro -> HeadlinerLogoArt(R.drawable.headliners_maestro)
    }

    /**
     * 판 없이 그리는 로고의 상자 높이 — 잉크의 긴 변이 [inkSize]가 되게 한다.
     * 가로로 긴 워드마크(K/DA)는 그림 높이를 절반만 준다(같은 높이면 폭이 네 배로 늘어 혼자 튄다).
     */
    fun logoBoxHeight(id: HeadlinerId, inkSize: Dp): Dp {
        val art = logo(id)
        return ((if (art.aspect > 1) inkSize.value / 2 else inkSize.value) / art.ink).roundToInt().dp
    }

    /**
     * 상자 왼쪽 끝에서 실제 그림 왼쪽 끝까지. 그림을 다른 요소의 세로선에 맞출 때 그만큼 당긴다.
     * Fit으로 남는 좌우 여백 + 원본 안 투명 여백(inkLeft). 그림 비율은 파일에서 읽는다(RN `Image.resolveAssetSource`).
     */
    fun logoInkLeft(resources: Resources, id: HeadlinerId, boxHeight: Dp): Dp {
        val art = logo(id)
        val px = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            .also { BitmapFactory.decodeResource(resources, art.small ?: art.res, it) }
        val boxW = boxHeight.value * art.aspect
        val drawnW = min(boxW, boxHeight.value * px.outWidth / px.outHeight)
        return ((boxW - drawnW) / 2 + drawnW * (art.inkLeft ?: if (art.aspect > 1) 0f else (1 - art.ink) / 2)).dp
    }

    /** 열혈 팬 21레벨 카드 윗변에 걸치는 Worlds 로고(파란 빛 두름). 625×633, 빛 여백을 빼면 77%가 그림. */
    object WorldsCardMark {
        val res = R.drawable.headliners_worlds_card
        const val INK = 0.77f
        const val ASPECT = 625f / 633f
    }

    /** 커맨드 라인 리롤 버튼. flash는 번쩍이는 순간의 레이어, lightIcon은 라이트 모드 그림자 판. */
    object CommandLineReroll {
        val icon = R.drawable.headliners_command_line_reroll
        val lightIcon = R.drawable.headliners_command_line_reroll_light
        val flash = R.drawable.headliners_command_line_reroll_flash
    }

    /** 펜타킬 스킬 카드 장식. 배경·골드 프레임은 증강 카드 것(`ui.cards.CardArt`)을 쓴다. */
    object SkillCardArt {
        val swirl = R.drawable.headliners_skill_card_swirl
        val iconFrame = R.drawable.headliners_skill_card_icon_frame
    }

    /** HEARTSTEEL 스티커 초상(256×128) */
    @DrawableRes fun stickerPortrait(id: StickerId): Int = when (id) {
        StickerId.Aphelios -> R.drawable.headliners_sticker_aphelios
        StickerId.Ezreal -> R.drawable.headliners_sticker_ezreal
        StickerId.Kayn -> R.drawable.headliners_sticker_kayn
        StickerId.Ksante -> R.drawable.headliners_sticker_ksante
        StickerId.Sett -> R.drawable.headliners_sticker_sett
        StickerId.Yone -> R.drawable.headliners_sticker_yone
    }
}

/**
 * 흰 로고 — 판 없이 그리면 라이트 모드에서 배경에 묻혀 글자색으로 칠한다.
 * HEARTSTEEL은 검은 윤곽이 있어 그대로 보이고, 칠하면 글자와 윤곽이 합쳐진다.
 */
private val WHITE_LOGOS = setOf(
    HeadlinerId.TrueDamage, HeadlinerId.Disco, HeadlinerId.CafeCuties, HeadlinerId.Worlds, HeadlinerId.Arcade, HeadlinerId.LaIlusion,
)

/**
 * 헤드라이너 로고 (RN `headliners/components/headliner-logo.tsx`).
 * 로고는 대부분 흰색이라 기본은 라이트 모드에서도 보이도록 어두운 판 위에 그린다(판 안쪽 여백 0.12).
 * [plain]은 판 없이 로고만(헤더) — [size]는 상자 높이, 폭은 로고 aspect를 따른다. 장식이라 접근성 트리에서 빠진다.
 */
@Composable
fun HeadlinerLogo(id: HeadlinerId, size: Dp, modifier: Modifier = Modifier, plain: Boolean = false) {
    val art = HeadlinerAssets.logo(id)
    if (plain) {
        val palette = LocalPalette.current
        // 라이트 전용 그림이 있으면(금색 커맨드 라인) 칠하지 않고 그걸로 바꾼다.
        Image(
            painterResource((if (!palette.isDark) art.light else null) ?: art.res),
            contentDescription = null,
            modifier = modifier.size(size * art.aspect, size),
            contentScale = ContentScale.Fit,
            colorFilter = if (!palette.isDark && id in WHITE_LOGOS) ColorFilter.tint(palette.text.primary) else null,
        )
    } else {
        Image(
            painterResource(art.res),
            contentDescription = null,
            modifier = modifier.size(size).background(HeroOverlay.cardBase, Radius.shape(Radius.md)).padding(size * 0.12f),
            contentScale = ContentScale.Fit,
        )
    }
}

/** 사용자 확인: 13종 plain 로고가 잉크 기준으로 같은 세로선(빨간 선)에 붙는지, 라이트에서 흰 로고가 칠해지는지. */
@Composable
private fun HeadlinerLogoGallery() {
    val palette = LocalPalette.current
    val res = LocalContext.current.resources
    val inkSize = 28.dp
    val lineX = Spacing.three + 40.dp + Spacing.three
    Column(
        Modifier.background(palette.surface.base)
            .drawWithContent {
                drawContent()
                drawLine(palette.status.danger, Offset(lineX.toPx(), 0f), Offset(lineX.toPx(), size.height), 1.dp.toPx())
            }
            .padding(Spacing.three),
        verticalArrangement = Arrangement.spacedBy(Spacing.two),
    ) {
        HeadlinerId.entries.forEach { id ->
            val box = HeadlinerAssets.logoBoxHeight(id, inkSize)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.three), verticalAlignment = Alignment.CenterVertically) {
                HeadlinerLogo(id, 40.dp)
                HeadlinerLogo(id, box, Modifier.offset(x = -HeadlinerAssets.logoInkLeft(res, id, box)), plain = true)
                Text(id.id, style = rnText(TypeStyle.Caption), color = palette.text.secondary)
            }
        }
    }
}

@Preview(name = "로고 다크", heightDp = 720) @Composable private fun LogoDark() = ProvidePalette(dark = true) { HeadlinerLogoGallery() }
@Preview(name = "로고 라이트", heightDp = 720) @Composable private fun LogoLight() = ProvidePalette(dark = false) { HeadlinerLogoGallery() }
