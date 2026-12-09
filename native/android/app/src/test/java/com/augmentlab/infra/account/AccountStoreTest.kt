package com.augmentlab.infra.account

import com.augmentlab.core.settings.MemoryKeyValueStore
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ApiErrorTest {
    @Test fun `오류 본문 해석 — code, 아니면 http_status, 429만 Retry-After`() {
        ApiError.parse(400, """{"error":{"code":"invalid_code"}}""").run { assertEquals(400 to "invalid_code", status to code); assertNull(retryAfter) }
        assertEquals("http_502", ApiError.parse(502, "<html>").code)
        assertEquals("http_500", ApiError.parse(500, """{"error":{}}""").code)
        assertEquals(60, ApiError.parse(429, """{"error":{"code":"rate_limited"}}""", "60").retryAfter)
        assertNull(ApiError.parse(400, "{}", "9").retryAfter)
        assertNull(ApiError.parse(429, "{}", "soon").retryAfter)
    }
}

class SessionTest {
    @Test fun `Session JSON — 서버 응답 모양 그대로, 모르는 필드 무시`() {
        val raw = """{"token":"${"t".repeat(43)}","expiresAt":"2027-03-09T00:00:00.000Z","user":{"id":"u1","email":"a@example.com"},"extra":1}"""
        val s = Json { ignoreUnknownKeys = true }.decodeFromString(Session.serializer(), raw)
        assertEquals(SessionUser("u1", "a@example.com"), s.user)
        val back = Json.parseToJsonElement(Json.encodeToString(Session.serializer(), s)).jsonObject
        assertEquals(setOf("token", "expiresAt", "user"), back.keys)
    }
}

class AccountStoreTest {
    private val session = Session("t".repeat(43), "2027-03-09T00:00:00.000Z", SessionUser("u1", "a@example.com"))
    private val calls = mutableListOf<HttpRequest>()
    private var reply: (HttpRequest) -> HttpResponse = { HttpResponse(204, "") }
    private val kv = MemoryKeyValueStore()
    private fun store(baseUrl: String = "https://api.example") = AccountStore(kv, baseUrl) { calls += it; reply(it) }

    @Test fun `로그인 → 저장·상태, 새 인스턴스가 복원, 깨진 값은 로그아웃`() {
        val a = store()
        assertEquals(AccountState.SignedOut(), a.account.value)
        a.signIn(session)
        assertEquals(AccountState.SignedIn(session.user), a.account.value)
        assertEquals(session.token, a.token())
        assertEquals(AccountState.SignedIn(session.user), store().account.value)
        kv.set(AccountStore.SESSION_KEY, "{oops")
        assertEquals(AccountState.SignedOut(), store().account.value)
    }

    @Test fun `요청 — Bearer·JSON 본문, 204는 null, 200은 JSON`() = runBlocking {
        val a = store()
        a.signIn(session)
        assertNull(a.api.request("POST", "/v1/auth/logout"))
        reply = { HttpResponse(200, """{"cursor":3}""") }
        val r = a.api.request("POST", "/v1/sync", buildJsonObject { put("cursor", JsonPrimitive(0)) })
        assertEquals("3", r!!.jsonObject["cursor"]!!.jsonPrimitive.content)
        assertEquals("https://api.example/v1/sync", calls.last().url)
        assertEquals("Bearer ${session.token}", calls.last().headers["Authorization"])
        assertEquals("application/json", calls.last().headers["Content-Type"])
        assertEquals("""{"cursor":0}""", calls.last().body)
    }

    @Test fun `네트워크 오류·주소 없음·실패 응답은 ApiError`() = runBlocking {
        reply = { throw IOException("down") }
        expectError(0, "network") { store().api.request("GET", "/v1/me") }
        expectError(0, "not_configured") { store(baseUrl = "").api.request("GET", "/v1/me") }
        reply = { HttpResponse(400, """{"error":{"code":"bad_request"}}""") }
        expectError(400, "bad_request") { store().api.request("GET", "/v1/me") }
    }

    @Test fun `로그아웃 — 서버에 알리고 session·sync 상태만 지운다(빌드 남김), 서버 실패여도 진행`() = runBlocking {
        val a = store()
        a.signIn(session)
        kv.set(AccountStore.SYNC_STATE_KEY, "{}")
        kv.set("builds:v1", "[1]")
        reply = { HttpResponse(500, "") }
        a.signOut()
        assertEquals(listOf("POST https://api.example/v1/auth/logout"), calls.map { "${it.method} ${it.url}" })
        assertEquals(setOf("builds:v1"), kv.values.keys)
        assertEquals(AccountState.SignedOut(), a.account.value)
    }

    @Test fun `로컬 로그아웃은 서버를 안 부른다`() = runBlocking {
        val a = store()
        a.signIn(session)
        a.signOut(local = true)
        assertTrue(calls.isEmpty())
        assertNull(a.token())
    }

    @Test fun `탈퇴 — 실패면 그대로 던지고, 성공하면 로컬도 지운다`() = runBlocking {
        val a = store()
        a.signIn(session)
        reply = { HttpResponse(500, """{"error":{"code":"internal"}}""") }
        expectError(500, "internal") { a.deleteAccount() }
        assertEquals(AccountState.SignedIn(session.user), a.account.value)
        reply = { HttpResponse(204, "") }
        a.deleteAccount()
        assertEquals("DELETE", calls.last().method)
        assertEquals(AccountState.SignedOut(), a.account.value)
    }

    @Test fun `401 — 보낸 토큰이 지금 토큰일 때만 로컬 로그아웃 + expired`() = runBlocking {
        val a = store()
        a.signIn(session)
        kv.set(AccountStore.SYNC_STATE_KEY, "{}")
        reply = { HttpResponse(401, """{"error":{"code":"unauthorized"}}""") }
        expectError(401, "unauthorized") { a.api.request("GET", "/v1/me") }
        assertEquals(AccountState.SignedOut(expired = true), a.account.value)
        assertNull(kv.get(AccountStore.SYNC_STATE_KEY))
        a.dismissExpired()
        assertEquals(AccountState.SignedOut(), a.account.value)

        // 요청 도중 다른 계정으로 로그인했으면 새 세션은 그대로
        a.signIn(session)
        val other = session.copy(token = "n".repeat(43))
        reply = { a.signIn(other); HttpResponse(401, "") }
        expectError(401, "http_401") { a.api.request("GET", "/v1/me") }
        assertEquals(other.token, a.token())
    }

    @Test fun `로그인 콜백 — 받아 두고 소비`() {
        val a = store()
        a.receive(AuthCallback("tk", null))
        assertEquals(AuthCallback("tk", null), a.authCallback.value)
        a.consumeAuthCallback()
        assertNull(a.authCallback.value)
    }

    private suspend fun expectError(status: Int, code: String, block: suspend () -> Unit) {
        try {
            block()
            fail("ApiError가 나야 한다")
        } catch (e: ApiError) {
            assertEquals(status to code, e.status to e.code)
        }
    }
}
