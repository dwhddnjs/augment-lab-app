package com.augmentlab.infra.sync

import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import com.augmentlab.core.settings.KeyValueStore
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.core.storage.SavedBuild
import com.augmentlab.core.sync.LocalBuilds
import com.augmentlab.core.sync.Prepared
import com.augmentlab.core.sync.SyncResponse
import com.augmentlab.core.sync.SyncState
import com.augmentlab.core.sync.applySync
import com.augmentlab.core.sync.prepareSync
import com.augmentlab.infra.account.AccountState
import com.augmentlab.infra.account.AccountStore
import com.augmentlab.infra.account.ApiError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * 빌드 동기화(spec sync.md §3.3·§4). MainActivity가 만들고 생명주기를 넘긴다.
 * - 로그인 직후 바로 / 빌드가 바뀌면 2초 뒤 / 앞으로 나올 때 마지막 뒤 30초 지났으면 / 뒤로 갈 때 보낼 게 있으면
 * - 한 번에 하나: 도는 중 계기가 오면 끝난 뒤 한 번 더. `again`이면 연속(최대 20번)
 * - 실패(네트워크·5xx)는 아무것도 안 바꾸고 다음 계기에. 429면 `Retry-After`까지 계기를 무시. 401은 ApiClient가 로컬 로그아웃
 * 모두 메인 스레드(BuildStore 규칙). 앱 스코프라 `onStop` 뒤에도 끝까지 돈다.
 */
class SyncService(
    private val account: AccountStore,
    private val builds: BuildStore,
    private val kv: KeyValueStore,
    private val scope: CoroutineScope = MainScope(),
    private val now: () -> Long = System::currentTimeMillis,
) {
    private var job: Job? = null
    private var pending = false
    private var debounce: Job? = null
    private var lastRun = 0L
    private var blockedUntil = 0L

    /** 직접 merge한 목록 — 이 변화로는 다시 보내지 않는다 */
    private var merged: List<SavedBuild>? = null

    fun start() {
        scope.launch {
            account.account.map { (it as? AccountState.SignedIn)?.user?.id }.distinctUntilChanged().filterNotNull().collect { trigger() }
        }
        scope.launch {
            snapshotFlow { builds.builds }.filterNotNull().drop(1).collect { if (it !== merged) onBuildsChanged() }
        }
    }

    /** 여러 번 바뀌면 마지막 뒤 2초에 한 번 */
    fun onBuildsChanged() {
        debounce?.cancel()
        debounce = scope.launch {
            delay(DEBOUNCE_MS)
            trigger()
        }
    }

    fun onForeground() {
        if (now() - lastRun >= FOREGROUND_GAP_MS) trigger()
    }

    /** 보낼 것(puts·dels)이 있을 때만 — 디바운스를 기다리지 않고 바로 */
    fun onBackground() {
        val user = userId() ?: return
        val p = prepareSync(local(), SyncState.decode(kv.get(KEY)), user) as? Prepared.Send ?: return
        if (p.request.puts.isEmpty() && p.request.dels.isEmpty()) return
        debounce?.cancel()
        trigger()
    }

    /** 지금 한 번 동기화하고 끝날 때까지(로그아웃 직전 등) */
    suspend fun flush() {
        debounce?.cancel()
        trigger()
        job?.join()
    }

    /** 로그아웃·다른 계정 — 동기화 기록 비우기(빌드는 안 지운다). AccountStore가 로그아웃·401·탈퇴 때 같은 키를 지운다 */
    fun reset() {
        runCatching { kv.remove(KEY) }
    }

    private fun trigger() {
        if (userId() == null || now() < blockedUntil) return
        if (job?.isActive == true) {
            pending = true
            return
        }
        lastRun = now()
        job = scope.launch {
            do {
                pending = false
                var rounds = 0
                while (rounds++ < MAX_ROUNDS && once()) Unit
            } while (pending && userId() != null && now() >= blockedUntil)
        }
    }

    private fun userId() = (account.account.value as? AccountState.SignedIn)?.user?.id

    private fun local() = LocalBuilds(builds.load(), builds.readFailed, builds.corrupt)

    /** 한 번 왕복. 곧바로 한 번 더 해야 하면 true */
    private suspend fun once(): Boolean {
        val user = userId() ?: return false
        val send = prepareSync(local(), SyncState.decode(kv.get(KEY)), user) as? Prepared.Send ?: return false
        val body = try {
            account.api.request("POST", "/v1/sync", send.request.toJson())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) { // ApiError(네트워크·5xx·429·401) · 깨진 응답 본문
            if (e is ApiError && e.status == 429) blockedUntil = now() + (e.retryAfter ?: 60) * 1000L
            return false
        }
        // 요청 도중 로그아웃·다른 계정 → 버린다
        if (userId() != user) return false
        val response = SyncResponse.parse(body) ?: return false
        val applied = applySync(send.state, send.request, response, builds.load().mapTo(HashSet()) { it.id })
        // 빌드 먼저, 기록은 나중(§3.3) — 반대면 중간에 죽었을 때 "synced엔 있고 로컬엔 없음" = 삭제로 읽힌다
        try {
            builds.merge(applied.merge.puts, applied.merge.dels)
            merged = builds.builds
        } catch (_: Exception) {
            return false
        }
        runCatching { kv.set(KEY, applied.state.encode()) }.onFailure { return false }
        return applied.again
    }

    companion object {
        const val KEY = AccountStore.SYNC_STATE_KEY
        const val DEBOUNCE_MS = 2_000L
        const val FOREGROUND_GAP_MS = 30_000L
        const val MAX_ROUNDS = 20
    }
}

/** 화면이 로그아웃 직전 `flush()`를 부르려고(spec/auth.md §6). MainActivity가 넣는다 */
val LocalSyncService = staticCompositionLocalOf<SyncService> { error("MainActivity가 넣는다") }
