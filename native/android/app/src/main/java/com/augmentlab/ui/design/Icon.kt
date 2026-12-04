package com.augmentlab.ui.design

import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.graphics.graphicsLayer
import android.content.res.AssetManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import com.augmentlab.R
import com.augmentlab.core.design.SfSymbols
import kotlinx.serialization.json.Json

/**
 * 아이콘 출처. RN과 같은 폰트 파일(A-00)의 글리프를 코드포인트로 그린다 — 모양이 RN과 같다.
 * [Sf]는 iOS 코드를 옮길 때 쓰는 별칭: android-mapping.md §3 표대로 MCI(탭바만 MI)로 바뀐다.
 */
sealed interface IconRef
data class Sf(val name: String) : IconRef
data class Mci(val name: String) : IconRef
data class Mi(val name: String) : IconRef

private val MciFont = FontFamily(Font(R.font.material_community_icons))
private val MiFont = FontFamily(Font(R.font.material_icons))

/** 장식이다 — 접근성 트리에서 뺀다(글자가 "U+F0450"처럼 읽히지 않게). 뜻이 있는 버튼은 버튼에 이름을 준다. */
@Composable
fun Icon(icon: IconRef, size: Dp, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    if (icon is Sf) Glyph.sf[icon.name]?.let { glyph ->
        Box(modifier.size(size), contentAlignment = Alignment.Center) { GlyphIcon(glyph, tint, Modifier.wrapContentSize(unbounded = true)) }
        return
    }
    val assets = LocalContext.current.assets
    val (font, cp) = when (icon) {
        is Mci -> MciFont to Glyphs.mci(assets)[icon.name]
        is Mi -> MiFont to Glyphs.mi(assets)[icon.name]
        is Sf -> SfSymbols.mi[icon.name]?.let { MiFont to Glyphs.mi(assets)[it] }
            ?: (MciFont to Glyphs.mci(assets)[SfSymbols.mci[icon.name] ?: icon.name])
    }
    val fontSize = with(LocalDensity.current) { size.toSp() } // 글자 크기 설정을 따르지 않는다(iOS fixedSize)
    Box(modifier.size(size).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        if (cp != null) Text(
            String(Character.toChars(cp)),
            (icon as? Sf)?.let { SfSymbols.scale[it.name] }?.let { f -> Modifier.graphicsLayer { scaleX = f; scaleY = f } } ?: Modifier,
            color = tint,
            style = TextStyle(
                fontFamily = font, fontSize = fontSize, lineHeight = fontSize,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            ),
        )
    }
}

/** glyphmap JSON(`이름 → 코드포인트`). 처음 쓸 때 한 번 읽는다. */
private object Glyphs {
    @Volatile private var mci: Map<String, Int>? = null
    @Volatile private var mi: Map<String, Int>? = null

    fun mci(a: AssetManager) = mci ?: load(a, "MaterialCommunityIcons").also { mci = it }
    fun mi(a: AssetManager) = mi ?: load(a, "MaterialIcons").also { mi = it }

    private fun load(a: AssetManager, name: String): Map<String, Int> =
        a.open("glyphmaps/$name.json").bufferedReader().use { Json.decodeFromString(it.readText()) }
}
