package com.augmentlab.feature.aram.reveal

import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.GameData
import com.augmentlab.core.headliners.HeadlinerId
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.feature.aram.cards.RealTime
import com.augmentlab.feature.aram.cards.RnEasing
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.HeadlinerColors
import com.augmentlab.ui.design.HeroOverlay
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.alpha
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.design.hasHangul
import com.augmentlab.ui.design.iosLineBox
import androidx.compose.ui.text.AnnotatedString
import com.augmentlab.ui.design.iosGlyphs
import com.augmentlab.ui.design.toColor
import com.augmentlab.ui.headliner.HeadlinerAssets
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val L = L10n(ko = mapOf("title" to "이번 무대의 헤드라이너"), en = mapOf("title" to "NOW ON STAGE"))

private val LOGO_W = 260.dp
private val LOGO_H = 180.dp
/** HEARTSTEEL은 면이 꽉 찬 글자라 같은 크기면 다른 로고보다 훨씬 무겁게 보인다. */
private fun logoScale(id: HeadlinerId) = if (id == HeadlinerId.Heartsteel) 0.78f else 1f
private val AURA = 460.dp
private val COPY_W = 340.dp
private const val HOLD_MS = 2600L
private const val FADE_OUT_MS = 300
private const val LOGO_FROM_SCALE = 1.08f
private const val DESC_LINE = 22f
private const val EYEBROW_TRACKING = 2f

/** Reanimated Keyframe 하나 — 0→1 진행값을 [delayMs] 뒤 [ms] 동안 [easing]으로. 시스템 애니메이션 배율 무시. */
@Composable
private fun keyframe(delayMs: Long, ms: Int, easing: Easing = RnEasing.outCubic): Float {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        withContext(RealTime) {
            delay(delayMs)
            p.animateTo(1f, tween(ms, easing = easing))
        }
    }
    return p.value
}

/**
 * 드래프트 첫머리 헤드라이너 등장 연출 (RN `headliner-reveal.tsx`). spec design-system §3.4 수치 그대로, 모든 타이밍이 시스템 배율 무시.
 * 화면 전체를 어두운 무대(두 모드 공통)로 덮고 왼쪽에 로고, 오른쪽에 이름. 2600ms 뒤 또는 아무 데나 탭하면 300ms 페이드 후 [onDone].
 * 끝은 애니메이션 콜백이 아니라 타이머로 잰다. 사라지는 동안에도 클릭 영역이 남아 연타가 뒤에 뜬 카드를 고르지 못한다.
 * 화면에서 빠지면 타이머가 같이 끊겨 [onDone]이 불리지 않는다(RN 타이머 정리와 같다).
 */
@Composable
fun HeadlinerReveal(id: HeadlinerId, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val entry = LocalGameData.current.headlinerTexts.headliners[id.id]
    val name = entry?.name.orEmpty()
    val description = entry?.description.orEmpty()
    val hex = HeadlinerColors.getValue(id.id)
    val color = hex.toColor()
    val t = L.t()

    val stage = remember { Animatable(1f) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(closing) {
        if (!closing) {
            delay(HOLD_MS)
            closing = true
        } else {
            launch(RealTime) { stage.animateTo(0f, tween(FADE_OUT_MS, easing = RnEasing.inOutQuad)) }
            delay(FADE_OUT_MS.toLong())
            onDone()
        }
    }

    val wash = keyframe(0, 700, RnEasing.inOutQuad) // Reanimated FadeIn 기본 곡선
    val logo = keyframe(120, 620)
    val rule = keyframe(460, 420)
    val copy = listOf(keyframe(560, 420), keyframe(620, 420), keyframe(700, 420))
    fun Modifier.copyIn(p: Float) = graphicsLayer {
        alpha = p
        translationX = -Spacing.double.toPx() * (1 - p)
    }

    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = stage.value }
            .background(HeroOverlay.cardBase)
            .clickable(interactionSource = null, indication = null, role = Role.Button) { closing = true }
            .semantics { contentDescription = "$name. $description" },
        contentAlignment = Alignment.Center,
    ) {
        // 위에서 떨어지는 무대 조명 — radial-gradient(ellipse 70% 90% at 28% 0%, C38 0%, C00 100%)
        Box(
            Modifier.matchParentSize().graphicsLayer { alpha = wash }.drawBehind {
                val rx = size.width * 0.7f
                val ry = size.height * 0.9f
                val center = Offset(size.width * 0.28f, 0f)
                val shader = RadialGradientShader(center, ry, listOf(hex.alpha("38"), hex.alpha("00")))
                shader.setLocalMatrix(Matrix().apply { setScale(rx / ry, 1f, center.x, center.y) }) // 원 → 타원
                drawRect(ShaderBrush(shader))
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.five), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(LOGO_W, LOGO_H).graphicsLayer {
                    alpha = logo
                    val s = LOGO_FROM_SCALE + (1 - LOGO_FROM_SCALE) * logo
                    scaleX = s
                    scaleY = s
                },
                contentAlignment = Alignment.Center,
            ) {
                // radial-gradient(circle, C47 0%, C14 42%, C00 70%) — 크기 기본값 farthest-corner(정사각 460의 반대각선)
                Box(
                    Modifier.requiredSize(AURA).drawBehind {
                        drawRect(
                            Brush.radialGradient(
                                0f to hex.alpha("47"), 0.42f to hex.alpha("14"), 0.7f to hex.alpha("00"),
                                center = center, radius = size.width / 2 * sqrt(2f),
                            ),
                        )
                    },
                )
                Image(
                    painterResource(HeadlinerAssets.logo(id).res), null,
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = logoScale(id)
                        scaleY = logoScale(id)
                    },
                    contentScale = ContentScale.Fit,
                )
            }

            Box(
                Modifier.size(width = hairline() * 2, height = LOGO_H - Spacing.five)
                    .graphicsLayer {
                        alpha = rule
                        scaleY = rule
                    }
                    .background(hex.alpha("80")),
            )

            Column(Modifier.width(COPY_W), verticalArrangement = Arrangement.spacedBy(Spacing.one)) {
                Text(
                    t("title"), Modifier.copyIn(copy[0]),
                    style = rnText(TypeStyle.Caption).copy(fontWeight = FontWeight.Bold, letterSpacing = EYEBROW_TRACKING.sp),
                    color = color,
                )
                val display = rnText(TypeStyle.Display).copy(fontWeight = FontWeight.ExtraBold, color = HeroOverlay.textPrimary)
                // 자동 줄임 때문에 BasicText — 앱 Text 래퍼의 SF 폭(iosGlyphs)·줄 상자(iosLineBox) 보정을 직접 건다
                BasicText(
                    AnnotatedString(name).iosGlyphs(display.fontWeight, display.fontSize), Modifier.copyIn(copy[1]).iosLineBox(display, name.hasHangul()),
                    style = display, maxLines = 1, softWrap = false,
                    // RN adjustsFontSizeToFit — 한 줄에 안 들어가면 줄인다
                    autoSize = TextAutoSize.StepBased(maxFontSize = display.fontSize),
                )
                Text(
                    keepHangulWords(description), Modifier.padding(top = Spacing.one).copyIn(copy[2]),
                    style = rnText(TypeStyle.Label.size, DESC_LINE).copy(lineBreak = LineBreak.Simple),
                    color = HeroOverlay.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 한글 음절 사이 WORD JOINER(U+2060) — RN `lineBreakStrategyIOS="hangul-word"`. 승격 후보(A-11·A-25a와 같은 방법). */
private val HANGUL_GAP = Regex("(?<=[가-힣])(?=[가-힣])")
private fun keepHangulWords(s: String) = s.replace(HANGUL_GAP, "⁠")

/** 13종을 차례로 — 끝나면(`onDone`) 다음 헤드라이너. 가로 화면 크기. */
@Preview(name = "헤드라이너 등장 13종", widthDp = 874, heightDp = 402)
@Composable
private fun HeadlinerRevealPreview() {
    val assets = LocalContext.current.assets
    val data = remember { GameData(AppLocale.ko) { f -> assets.open("data/$f").bufferedReader().use { it.readText() } } }
    var i by remember { mutableIntStateOf(0) }
    ProvideAppSettings(remember { AppSettings(MemoryKeyValueStore()) }) {
        CompositionLocalProvider(LocalGameData provides data) {
            androidx.compose.runtime.key(i) {
                HeadlinerReveal(HeadlinerId.entries[i % HeadlinerId.entries.size], onDone = { i++ })
            }
        }
    }
}
