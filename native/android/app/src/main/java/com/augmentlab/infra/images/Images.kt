package com.augmentlab.infra.images

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.augmentlab.R
import com.augmentlab.core.data.Cdn
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.IconRef
import com.augmentlab.ui.design.LocalPalette
import kotlin.math.roundToInt

// 캐시는 Coil 기본 싱글턴 로더(memory + disk) 그대로 — 디스크는 크기 LRU만 있고 시간 만료가 없다(RN은 1주 만료였다).

/**
 * 원격(DDragon/CDragon) 이미지 공용 로더 (RN `remote-image.tsx`). spec/design-system.md §2.8.
 * - 로딩 중·투명 영역 뒤에 `surface.raised`를 깔아 첫 설치 때 빈 박스가 깜빡이지 않게 한다.
 * - 200ms 크로스페이드, Crop.
 * 모서리는 호출측 `modifier.clip(...)`(배경까지 같이 잘린다). 증강 아이콘처럼 폴백이 필요하면 [AugmentImage].
 * [contentDescription]이 없으면 접근성 트리에서 빠진다(장식).
 */
@Composable
fun RemoteImage(
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = null,
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current).data(url).crossfade(FADE_MS).build(),
        contentDescription = contentDescription,
        modifier = (if (size != null) modifier.size(size) else modifier).background(LocalPalette.current.surface.raised),
        contentScale = contentScale,
    )
}

/**
 * 증강 아이콘 로더 (RN `augment-image.tsx`). spec/design-system.md §2.8.
 * 앱에 넣어 둔 아이콘 → CDragon large(256px) → base(컬러 원본) → small(흰 라인아트) → 희귀도 글리프.
 * 일부 증강은 `_large`가 404라 base로 컬러를 살린다. 페이드 없음. 테두리·이름 같은 장식은 호출측 몫.
 *
 * @param tint 폴백 글리프 색 — 보통 희귀도 색
 * @param fallbackGlyph 아이콘을 끝내 못 받았을 때 — 보통 `Mci(RarityColors.glyph(rarity))`
 * @param fallbackRatio 글리프 크기 = size × ratio
 */
@Composable
fun AugmentImage(
    iconPath: String,
    size: Dp,
    tint: Color,
    fallbackGlyph: IconRef,
    modifier: Modifier = Modifier,
    fallbackRatio: Float = 0.62f,
) {
    val local = Cdn.localAugmentIcon(iconPath)?.let(LOCAL_AUGMENT_DRAWABLES::get)
    val urls = if (iconPath.isEmpty()) emptyList() else Cdn.augmentImageUrls(iconPath)
    // 지금 시도 중인 체인 위치. 실패할 때마다 다음 URL로, 다른 증강으로 바뀌면 처음부터.
    var step by remember(iconPath) { mutableIntStateOf(0) }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        when {
            local != null -> Image(painterResource(local), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            step < urls.size -> AsyncImage(
                model = urls[step],
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                onError = { step++ },
            )
            else -> Icon(fallbackGlyph, (size.value * fallbackRatio).roundToInt().dp, tint = tint)
        }
    }
}

private const val FADE_MS = 200

/**
 * `Cdn.localAugmentIcon`이 주는 drawable 이름 → 리소스. 이름으로 찾지(`getIdentifier`) 않고 직접 적는다 —
 * release의 리소스 축소(shrinkResources)가 코드에서 참조하는 것만 남기기 때문이다.
 */
private val LOCAL_AUGMENT_DRAWABLES = mapOf(
    "augments_armoredimpact" to R.drawable.augments_armoredimpact,
    "augments_bees" to R.drawable.augments_bees,
    "augments_bigshot" to R.drawable.augments_bigshot,
    "augments_bluenote" to R.drawable.augments_bluenote,
    "augments_enchantedbuttery" to R.drawable.augments_enchantedbuttery,
    "augments_heavyisthecrown" to R.drawable.augments_heavyisthecrown,
    "augments_stillhere" to R.drawable.augments_stillhere,
    "augments_takeemdowndowndown" to R.drawable.augments_takeemdowndowndown,
    "augments_theboomandthebass" to R.drawable.augments_theboomandthebass,
    "augments_totentanz" to R.drawable.augments_totentanz,
)
