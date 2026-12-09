package com.augmentlab.infra.sync

import com.augmentlab.core.settings.KeyValueStore
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.infra.account.AccountStore

/**
 * 빌드 동기화 — 스텁(A-70). A-72가 채운다(spec/sync.md): 바뀌면 2초 뒤·앞으로 나올 때·뒤로 갈 때 못 보낸 게 있으면.
 * MainActivity가 만들고 생명주기를 넘긴다. 필요한 의존성은 미리 받아 둔다.
 */
@Suppress("unused", "UNUSED_PARAMETER")
class SyncService(account: AccountStore, builds: BuildStore, kv: KeyValueStore) {
    fun start() {}
    fun onBuildsChanged() {}
    fun onForeground() {}
    fun onBackground() {}

    /** 지금 한 번 동기화하고 끝날 때까지(로그아웃 직전 등) */
    suspend fun flush() {}

    /** 로그아웃·다른 계정 — 동기화 기록 비우기 */
    fun reset() {}
}
