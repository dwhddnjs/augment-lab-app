package com.augmentlab.core.sync

import com.augmentlab.core.storage.SavedBuild
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 공용 시나리오 표(docs/migration/spec/sync-cases.json)를 저장소에서 그대로 읽는다 — iOS·웹과 같은 표 */
class SyncLogicTest {
    private val cases: JsonObject = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "docs/migration/spec/sync-cases.json") }.first { it.isFile }
        .readText().let(Json::parseToJsonElement).jsonObject

    private fun build(id: String) = SavedBuild(id = id, championId = "Ahri", augmentIds = emptyList(), itemIds = emptyList(), createdAt = "2026-12-09T00:00:00.000Z")
    private fun ids(el: JsonElement?) = el!!.jsonArray.map { it.jsonPrimitive.content }
    private fun state(el: JsonElement?) = el?.takeIf { it !is JsonNull }?.jsonObject?.let {
        SyncState(it["userId"]!!.jsonPrimitive.content, it["cursor"]!!.jsonPrimitive.long, ids(it["synced"]))
    }
    private fun request(o: JsonObject) = SyncRequest(o["cursor"]!!.jsonPrimitive.long, ids(o["puts"]).map(::build), ids(o["dels"]), o["more"]!!.jsonPrimitive.boolean)

    /** 표의 change → 서버 응답 모양 그대로 만들어 [SyncResponse.parse]까지 거친다 */
    private fun response(o: JsonObject): SyncResponse {
        val changes = o["changes"]!!.jsonArray.map { c ->
            val id = c.jsonObject["id"]!!.jsonPrimitive.content
            when {
                c.jsonObject["deleted"]?.jsonPrimitive?.boolean == true -> JsonObject(mapOf("id" to JsonPrimitive(id), "deleted" to JsonPrimitive(true)))
                else -> {
                    val b = build(id).toJson()
                    val mode = c.jsonObject["mode"]
                    JsonObject(mapOf("id" to JsonPrimitive(id), "build" to if (mode == null) b else JsonObject(b + ("mode" to mode))))
                }
            }
        }
        val raw = JsonObject(o + ("changes" to JsonArray(changes)))
        return SyncResponse.parse(raw)!!
    }

    @Test fun prepare() {
        val list = cases["prepare"]!!.jsonArray
        assertTrue(list.size >= 8)
        for (el in list) {
            val c = el.jsonObject
            val name = c["name"]!!.jsonPrimitive.content
            val local = c["local"]!!.jsonObject
            val got = prepareSync(
                LocalBuilds(ids(local["ids"]).map(::build), local["readFailed"]!!.jsonPrimitive.boolean, local["corrupt"]!!.jsonPrimitive.boolean),
                state(c["state"]), c["userId"]!!.jsonPrimitive.content, c["maxPuts"]?.jsonPrimitive?.int ?: 200,
            )
            val exp = c["expect"]!!.jsonObject
            if (exp["kind"]!!.jsonPrimitive.content == "skip") {
                assertEquals(name, Prepared.Skip, got)
                continue
            }
            got as Prepared.Send
            assertEquals(name, exp["cursor"]!!.jsonPrimitive.long, got.request.cursor)
            assertEquals(name, ids(exp["puts"]), got.request.puts.map { it.id })
            assertEquals(name, ids(exp["dels"]).sorted(), got.request.dels.sorted())
            assertEquals(name, exp["more"]!!.jsonPrimitive.boolean, got.request.more)
            val s = state(exp["state"])!!
            assertEquals(name, s.copy(synced = s.synced.sorted()), got.state.copy(synced = got.state.synced.sorted()))
        }
    }

    @Test fun apply() {
        val list = cases["apply"]!!.jsonArray
        assertTrue(list.size >= 12)
        for (el in list) {
            val c = el.jsonObject
            val name = c["name"]!!.jsonPrimitive.content
            val got = applySync(state(c["state"])!!, request(c["request"]!!.jsonObject), response(c["response"]!!.jsonObject), ids(c["localNow"]).toSet())
            val exp = c["expect"]!!.jsonObject
            val merge = exp["merge"]!!.jsonObject
            assertEquals(name, ids(merge["puts"]).sorted(), got.merge.puts.map { it.id }.sorted())
            assertEquals(name, ids(merge["dels"]).sorted(), got.merge.dels.sorted())
            val s = state(exp["state"])!!
            assertEquals(name, s.copy(synced = s.synced.sorted()), got.state.copy(synced = got.state.synced.sorted()))
            assertEquals(name, exp["again"]!!.jsonPrimitive.boolean, got.again)
        }
    }

    @Test fun stateRoundTripAndBrokenState() {
        val s = SyncState("u1", 42, listOf("b1", "b2"))
        assertEquals(s, SyncState.decode(s.encode()))
        assertEquals(null, SyncState.decode("{broken"))
        assertEquals(null, SyncState.decode(null))
    }

    @Test fun requestBodyKeepsBuildJson() {
        val body = SyncRequest(5, listOf(build("b1")), listOf("b2")).toJson()
        assertEquals(5L, body["cursor"]!!.jsonPrimitive.long)
        assertEquals("Ahri", body["puts"]!!.jsonArray[0].jsonObject["championId"]!!.jsonPrimitive.content)
        assertEquals(listOf("b2"), ids(body["dels"]))
        assertEquals("요청에 more는 안 보낸다", null, body["more"])
    }

    @Test fun brokenResponseIsNull() {
        assertEquals(null, SyncResponse.parse(JsonPrimitive("x")))
        assertEquals(null, SyncResponse.parse(JsonObject(mapOf("changes" to JsonArray(emptyList())))))
    }
}
