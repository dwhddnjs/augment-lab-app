package com.augmentlab.infra.account

import androidx.compose.runtime.staticCompositionLocalOf
import com.augmentlab.core.settings.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// 계정 상태(spec/auth.md §1·§6) — 앱 전용 SharedPreferences 키 `session`에 Session JSON.
// 로그아웃·401·탈퇴 모두 빌드는 남기고 `session`·`sync:state`만 지운다.

@Serializable
data class SessionUser(val id: String, val email: String)

/** 로그인 응답(spec/api.md §2) 그대로 */
@Serializable
data class Session(val token: String, val expiresAt: String, val user: SessionUser)

sealed interface AccountState {
    /** [expired]: 401로 풀렸다 — "다시 로그인해 주세요"를 한 번 보여 주고 [AccountStore.dismissExpired] */
    data class SignedOut(val expired: Boolean = false) : AccountState
    data class SignedIn(val user: SessionUser) : AccountState
}

/** 구글 로그인 뒤 돌아온 딥링크 `augmentlab://auth?ticket=…|error=…` */
data class AuthCallback(val ticket: String?, val error: String?)

class AccountStore(private val kv: KeyValueStore, baseUrl: String, transport: HttpTransport = UrlConnectionTransport) {
    private val state = MutableStateFlow(read()?.let { AccountState.SignedIn(it.user) } ?: AccountState.SignedOut())
    val account: StateFlow<AccountState> = state.asStateFlow()

    /** 이 계정 토큰을 다는 API 클라이언트. A-71·A-72는 이것만 쓴다 */
    val api = ApiClient(baseUrl, ::token, onUnauthorized = { clear(expired = true) }, transport)

    /**
     * 구글 로그인 왕복 — A-71이 브라우저를 열기 전에 [pendingVerifier]를 두고, 셸(Router)이 딥링크를 [receive]로 넘긴다.
     * ponytail: verifier는 메모리에만 — 브라우저에 있는 동안 프로세스가 죽으면 교환이 실패하고 다시 시도하게 된다
     */
    var pendingVerifier: String? = null
    private val callback = MutableStateFlow<AuthCallback?>(null)
    val authCallback: StateFlow<AuthCallback?> = callback.asStateFlow()

    fun receive(cb: AuthCallback) {
        callback.value = cb
    }

    fun consumeAuthCallback() {
        callback.value = null
    }

    fun token(): String? = read()?.token

    fun signIn(session: Session) {
        kv.set(SESSION_KEY, json.encodeToString(Session.serializer(), session))
        state.value = AccountState.SignedIn(session.user)
    }

    /** local = 서버에 안 알림. 아니면 `POST /v1/auth/logout`(실패해도 진행). 마지막 동기화는 부르는 쪽(A-72 `flush`)이 먼저 */
    suspend fun signOut(local: Boolean = false) {
        if (!local && token() != null) runCatching { api.request("POST", "/v1/auth/logout") }
        clear(expired = false)
    }

    /** `DELETE /v1/me` → 성공하면 로컬 로그아웃. 실패면 [ApiError]를 던지고 그대로 */
    suspend fun deleteAccount() {
        api.request("DELETE", "/v1/me")
        clear(expired = false)
    }

    fun dismissExpired() {
        if (state.value is AccountState.SignedOut) state.value = AccountState.SignedOut()
    }

    private fun read(): Session? = runCatching { kv.get(SESSION_KEY)?.let { json.decodeFromString(Session.serializer(), it) } }.getOrNull()

    private fun clear(expired: Boolean) {
        runCatching { kv.remove(SESSION_KEY) }
        runCatching { kv.remove(SYNC_STATE_KEY) }
        state.value = AccountState.SignedOut(expired)
    }

    companion object {
        const val SESSION_KEY = "session"
        const val SYNC_STATE_KEY = "sync:state"
        private val json = Json { ignoreUnknownKeys = true }
    }
}

val LocalAccountStore = staticCompositionLocalOf<AccountStore> { error("MainActivity가 넣는다") }
