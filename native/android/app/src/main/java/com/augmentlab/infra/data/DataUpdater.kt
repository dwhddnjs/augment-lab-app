package com.augmentlab.infra.data

import android.content.Context
import com.augmentlab.core.data.Cdn
import com.augmentlab.core.data.DataRelease
import com.augmentlab.core.data.ReleaseManifest
import com.augmentlab.infra.images.PrewarmService
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 새 데이터 릴리스를 뒤에서 받아 두기(spec data-release.md §2.2·§2.3). MainActivity가 만들고 생명주기를 넘긴다.
 * - 켜지고 5초 뒤 한 번, 앞으로 나올 때 마지막 확인이 24시간보다 오래됐으면 한 번(ETag → 304면 수백 바이트)
 * - 새 릴리스면 15개 받기 → 크기·sha256 → 두 로케일 디코드 → 이미지 미리 받기 → 이름 바꾸기. **지금 화면은 그대로**, 다음 실행에 적용
 * - 앱이 10초 살아 있으면 크래시 카운터를 푼다
 * 실패는 조용히 — 다음 계기에 다시.
 */
class DataUpdater(context: Context, private val release: DataRelease = DataRelease(context.filesDir)) {
    private val context = context.applicationContext
    private val scope = MainScope()
    private var job: Job? = null

    fun start() {
        scope.launch {
            delay(HEALTHY_AFTER_MS)
            withContext(Dispatchers.IO) { runCatching { release.markHealthy() } }
        }
        job = scope.launch {
            delay(FIRST_CHECK_MS)
            check()
        }
    }

    fun onForeground() {
        if (job?.isActive == true) return
        val last = release.get(DataRelease.CHECKED_AT)?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0L
        if (System.currentTimeMillis() - last < RECHECK_MS) return
        job = scope.launch { check() }
    }

    private suspend fun check() {
        val (manifest, etag) = withContext(Dispatchers.IO) { runCatching { fetchManifest() }.getOrNull() } ?: return
        // ETag는 끝까지 받은 뒤에만 — 도중에 실패했으면 다음 확인이 304로 건너뛰지 않게
        val done = manifest == null || run {
            val staged = withContext(Dispatchers.IO) { release.stage(manifest, ::download) } ?: return
            runCatching { PrewarmService.prepare(context, staged.data) }
            withContext(Dispatchers.IO) { release.commit(staged) }
        }
        if (done && etag != null) withContext(Dispatchers.IO) { runCatching { release.set(DataRelease.ETAG, etag) } }
    }

    /** null = 304·실패. (null, etag) = 이미 아는 릴리스. (매니페스트, etag) = 새 릴리스 */
    private fun fetchManifest(): Pair<ReleaseManifest?, String?>? {
        val conn = open(MANIFEST_PATH)
        release.get(DataRelease.ETAG)?.let { conn.setRequestProperty("If-None-Match", it) }
        try {
            val status = conn.responseCode
            release.set(DataRelease.CHECKED_AT, Instant.now().toString())
            if (status != HttpURLConnection.HTTP_OK) return null // 304 포함
            val text = conn.inputStream.use { it.readBytes().decodeToString() }
            val manifest = ReleaseManifest.parse(text) ?: return null
            return manifest.takeUnless { release.isKnown(it.releaseId) } to conn.getHeaderField("ETag")
        } finally {
            conn.disconnect()
        }
    }

    private fun download(path: String): ByteArray {
        val conn = open(path)
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode} $path")
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(path: String) = (URL(Cdn.DATA_ORIGIN + path).openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
    }

    companion object {
        const val MANIFEST_PATH = "/data/v1/manifest.json"
        const val FIRST_CHECK_MS = 5_000L
        const val HEALTHY_AFTER_MS = 10_000L
        const val RECHECK_MS = 24 * 60 * 60 * 1000L
        const val TIMEOUT_MS = 15_000
    }
}
