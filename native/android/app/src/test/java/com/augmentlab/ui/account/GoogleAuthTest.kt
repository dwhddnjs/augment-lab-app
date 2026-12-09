package com.augmentlab.ui.account

import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.infra.account.ApiError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAuthTest {
    @Test fun challengeRfc7636AppendixB() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", challengeOf("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }

    @Test fun verifierShape() {
        val v = newVerifier()
        assertTrue(v, Regex("^[A-Za-z0-9_-]{43}$").matches(v)) // 서버 검사: [A-Za-z0-9._~-]{43,128}
        assertTrue(newVerifier() != v)
    }

    @Test fun startUrl() {
        assertEquals(
            "http://10.0.2.2:4012/v1/auth/google/start?platform=android&challenge=E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            googleStartUrl("http://10.0.2.2:4012/", "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"),
        )
    }

    @Test fun pendingVerifierOnceAndExpires() {
        var now = 1_000L
        val kv = MemoryKeyValueStore()
        val p = PendingVerifier(kv) { now }
        p.save("abc")
        assertEquals("abc", p.take())
        assertNull("한 번 꺼내면 지운다", p.take())
        p.save("abc")
        now += PendingVerifier.TTL_MS + 1
        assertNull("10분이 지나면 버린다", p.take())
        kv.values[PendingVerifier.KEY] = "broken"
        assertNull(p.take())
    }

    @Test fun errorTexts() {
        val t = L.t(com.augmentlab.core.data.AppLocale.ko)
        assertNull(errorText(t, "cancelled"))
        assertEquals("요청이 너무 잦아요. 42초 뒤에 다시 시도해 주세요.", errorText(t, ApiError(429, "rate_limited", 42)))
        assertEquals(t("rate_limited_soon"), errorText(t, ApiError(429, "rate_limited")))
        assertEquals(t("expired_flow"), errorText(t, ApiError(400, "invalid_ticket")))
        assertEquals(t("network"), errorText(t, ApiError(0, "network")))
        assertEquals(t("unknown"), errorText(t, IllegalStateException()))
        assertEquals("That code is wrong or expired. Please check it again.", errorText(L.t(com.augmentlab.core.data.AppLocale.en), "invalid_code"))
    }
}
