package com.augmentlab.ui.account

import com.augmentlab.core.settings.KeyValueStore
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

// 구글 로그인(서버 경유 PKCE, spec auth.md §3) — 순수 함수. 브라우저를 열고 돌아오는 건 AccountSection
private val b64 = Base64.getUrlEncoder().withoutPadding()

/** 32바이트 난수 → base64url 43자 */
internal fun newVerifier(random: SecureRandom = SecureRandom()): String = b64.encodeToString(ByteArray(32).also(random::nextBytes))

/** S256 challenge = base64url(sha256(verifier)) */
internal fun challengeOf(verifier: String): String = b64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))

internal fun googleStartUrl(api: String, challenge: String): String =
    "${api.trimEnd('/')}/v1/auth/google/start?platform=android&challenge=${URLEncoder.encode(challenge, "UTF-8")}"

/**
 * 브라우저에 가 있는 동안 verifier를 잠깐(10분) 둔다 — 그 사이 프로세스가 죽어도 딥링크로 돌아오면 교환할 수 있게.
 * 한 번 꺼내면 지운다.
 */
internal class PendingVerifier(private val kv: KeyValueStore, private val now: () -> Long = System::currentTimeMillis) {
    fun save(verifier: String) = kv.set(KEY, "${now()}|$verifier")

    fun take(): String? {
        val raw = runCatching { kv.get(KEY) }.getOrNull() ?: return null
        runCatching { kv.remove(KEY) }
        val at = raw.substringBefore('|').toLongOrNull() ?: return null
        return raw.substringAfter('|').takeIf { now() - at in 0..TTL_MS && it.isNotEmpty() }
    }

    companion object {
        const val KEY = "auth:verifier"
        const val TTL_MS = 10 * 60 * 1000L
    }
}
