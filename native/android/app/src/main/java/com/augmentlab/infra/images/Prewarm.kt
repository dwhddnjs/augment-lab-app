package com.augmentlab.infra.images

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil3.SingletonImageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import com.augmentlab.core.data.GameData
import com.augmentlab.core.settings.KeyValueStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 이미지 미리 받기 (RN `image-prewarm.ts`의 `prefetchOne`). spec/app-shell.md §6.
 * 프리웜과 화면별 prefetch(챔피언·아이템 선택, 드래프트 카드·펜타킬 스펠)가 같이 쓴다.
 */
object ImagePrefetch {
    /** 한 장이 응답 없이 매달려 전체 진행률을 멈추지 않게 하는 URL별 상한 */
    const val TIMEOUT_MS = 15_000L

    /**
     * 체인을 앞에서부터 받는다. 받으면 멈추고, 실패(404 등)면 다음 URL.
     * 시간 초과도 멈춘다 — 파일이 없는 게 아니라 네트워크 문제라 다음 URL도 소용없다.
     * 시간 초과돼도 다운로드는 취소하지 않는다(RN과 같이, 늦게라도 받으면 캐시에 남는다) — 기다림만 끊는다.
     */
    suspend fun prefetch(context: Context, chain: List<String>) {
        val loader = SingletonImageLoader.get(context)
        for (url in chain) {
            val job = loader.enqueue(ImageRequest.Builder(context).data(url).build()).job
            if (withTimeoutOrNull(TIMEOUT_MS) { job.await() } !is ErrorResult) return
        }
    }

    /** 화면(AugmentImage)은 체인 첫 URL부터 그리므로, 첫 URL이 디스크에 있어야 "받아 둔 것"이다. 디스크 I/O — 메인에서 부르지 않는다. */
    fun isCached(context: Context, chain: List<String>): Boolean {
        val first = chain.firstOrNull() ?: return true
        return SingletonImageLoader.get(context).diskCache?.openSnapshot(first)?.use { true } ?: false
    }
}

/**
 * 첫 설치 프리웜 (RN `image-prewarm.ts` + `use-image-prewarm.ts`). spec/app-shell.md §6.
 *
 * 첫 설치에 한해 설치 화면(A-06c)에 진행률을 보여 주며 아이콘을 전부 받고, 끝나면 완료 플래그를 찍는다.
 * 그다음 부팅부터는 UI 없이 첫 URL이 캐시에 없는 것만 채운다 — 업데이트로 데이터가 늘었거나 캐시가 지워졌을 때.
 * 앱이 포그라운드로 돌아올 때마다 다시 채운다([ImagePrewarmEffect]). 앱 수명 동안 하나만 만든다(부팅 때).
 */
class PrewarmService(context: Context, data: GameData, private val store: KeyValueStore) {
    private val context = context.applicationContext
    private val chains = prewarmChains(data)
    /** ddragon 버전이 바뀌면(에셋 교체) 다시 받도록 버전을 키에 넣는다. */
    private val flagKey = "prewarm:done:${data.version.ddragonVersion}"

    /** 완료 플래그가 없다 = 첫 설치. 읽기 실패는 "아직 안 받음"으로(RN과 같음). 동기로 읽어 첫 프레임부터 정해진다. */
    val isFirstRun = runCatching { store.get(flagKey) }.getOrNull() == null

    /** 0~1. 실패·시간 초과도 끝난 것으로 센다 → 오프라인이어도 100%에 닿아 앱이 잠기지 않는다. */
    var progress by mutableFloatStateOf(0f)
        private set

    /** 설치 화면을 띄울지 */
    val showSetup get() = isFirstRun && progress < 1f

    private val scope = MainScope() // 작업자·진행률이 메인 스레드 하나에서 돈다 → 카운터에 잠금이 필요 없다
    private var started = false
    /** 첫 설치 또는 보충 중인 작업 — 도는 동안 보충 요청은 무시한다. */
    private var job: Job? = null

    /** 부팅 때 한 번(두 번 불러도 한 번만 돈다). */
    fun start() {
        if (started) return
        started = true
        if (!isFirstRun) return topUp()
        job = scope.launch {
            var done = 0
            fetchAll(chains) { progress = ++done / chains.size.toFloat() }
            progress = 1f
            runCatching { store.set(flagKey, "1") }
        }
    }

    /** 첫 URL이 디스크에 없는 체인만 조용히 받는다. 연달아 불려도(첫 설치 중에도) 한 번만 돈다. */
    fun topUp() {
        if (job?.isActive == true) return
        job = scope.launch {
            val missing = withContext(Dispatchers.IO) { chains.filterNot { ImagePrefetch.isCached(context, it) } }
            fetchAll(missing)
        }
    }

    /** 작업자 [CONCURRENCY]개로 받는다. 체인 하나가 끝날 때마다(성공·실패 무관) [onEach]. */
    private suspend fun fetchAll(list: List<List<String>>, onEach: () -> Unit = {}) = coroutineScope {
        var next = 0
        repeat(minOf(CONCURRENCY, list.size)) {
            launch {
                while (next < list.size) {
                    ImagePrefetch.prefetch(context, list[next++])
                    onEach()
                }
            }
        }
    }

    companion object {
        const val CONCURRENCY = 12
    }
}

/** 앱 루트에 한 번 건다(A-06c). 처음 올라올 때 `start()`, 포그라운드로 돌아올 때마다 `topUp()`. */
@Composable
fun ImagePrewarmEffect(service: PrewarmService) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        service.start()
        service.topUp() // 첫 ON_START에선 start()가 띄운 작업이 돌고 있어 무시된다
    }
}
