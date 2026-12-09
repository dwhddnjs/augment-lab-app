package com.augmentlab.infra.account

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// 서버 API(spec/api.md §0·§2) — HttpURLConnection + Bearer. 오류는 ApiError, 401이면 로컬 로그아웃.

/** status 0 = 서버에 닿지 못함(`network`) 또는 주소 없음(`not_configured`). 429면 [retryAfter]초 */
class ApiError(val status: Int, val code: String, val retryAfter: Int? = null) : Exception(code) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** 응답 → 오류. 본문이 `{error:{code}}`가 아니면 `http_<status>` */
        fun parse(status: Int, body: String, retryAfterHeader: String? = null): ApiError {
            val code = runCatching { json.parseToJsonElement(body).jsonObject["error"]!!.jsonObject["code"]!!.jsonPrimitive.contentOrNull }
                .getOrNull() ?: "http_$status"
            val wait = retryAfterHeader?.trim()?.toIntOrNull()?.takeIf { status == 429 && it > 0 }
            return ApiError(status, code, wait)
        }
    }
}

data class HttpRequest(val method: String, val url: String, val headers: Map<String, String>, val body: String?)
data class HttpResponse(val status: Int, val body: String, val retryAfter: String? = null)

/** 막히는(blocking) 전송 — 테스트는 가짜로 바꾼다. IOException은 네트워크 오류 */
fun interface HttpTransport {
    fun send(request: HttpRequest): HttpResponse
}

object UrlConnectionTransport : HttpTransport {
    override fun send(request: HttpRequest): HttpResponse {
        val c = URL(request.url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = request.method
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.useCaches = false
            request.headers.forEach(c::setRequestProperty)
            if (request.body != null) {
                c.doOutput = true
                c.outputStream.use { it.write(request.body.toByteArray()) }
            }
            val status = c.responseCode
            val stream = if (status >= 400) c.errorStream else c.inputStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return HttpResponse(status, body, c.getHeaderField("Retry-After"))
        } finally {
            c.disconnect()
        }
    }
}

/**
 * 서버 API. Bearer는 [token]이 주는 지금 토큰. 받은 401이 **보낸 토큰 = 지금 토큰**일 때만 [onUnauthorized]
 * (요청 도중 다른 계정으로 바뀌었으면 새 세션을 지우지 않는다).
 *
 *     val me = api.request("GET", "/v1/me")?.let { json.decodeFromJsonElement<Me>(it) }
 */
class ApiClient(
    private val baseUrl: String,
    private val token: () -> String?,
    private val onUnauthorized: () -> Unit,
    private val transport: HttpTransport = UrlConnectionTransport,
) {
    /** 204·빈 본문이면 null */
    suspend fun request(method: String, path: String, body: JsonElement? = null): JsonElement? {
        if (baseUrl.isEmpty()) throw ApiError(0, "not_configured")
        val sent = token()
        val headers = buildMap {
            put("Accept", "application/json")
            if (sent != null) put("Authorization", "Bearer $sent")
            if (body != null) put("Content-Type", "application/json")
        }
        val res = withContext(Dispatchers.IO) {
            try {
                transport.send(HttpRequest(method, baseUrl.trimEnd('/') + path, headers, body?.toString()))
            } catch (_: IOException) {
                throw ApiError(0, "network")
            }
        }
        if (res.status == 401 && sent != null && token() == sent) onUnauthorized()
        if (res.status !in 200..299) throw ApiError.parse(res.status, res.body, res.retryAfter)
        return res.body.takeIf { it.isNotBlank() }?.let(Json::parseToJsonElement)
    }
}
