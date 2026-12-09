package com.augmentlab.core.sync

import com.augmentlab.core.storage.SavedBuild
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

// 빌드 동기화 순수 함수(spec sync.md §3) — 저장소·네트워크 없음. iOS·웹과 같은 시나리오 표(sync-cases.json)로 검사한다.

/** `sync:state` — 서버와 마지막으로 맞춘 빌드 id 집합 */
@Serializable
data class SyncState(val userId: String, val cursor: Long = 0, val synced: List<String> = emptyList()) {
    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fresh(userId: String) = SyncState(userId)

        /** 없거나 깨졌으면 null */
        fun decode(raw: String?): SyncState? = raw?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }
    }
}

data class SyncRequest(val cursor: Long, val puts: List<SavedBuild>, val dels: List<String>, val more: Boolean = false) {
    fun toJson() = JsonObject(
        mapOf(
            "cursor" to JsonPrimitive(cursor),
            "puts" to JsonArray(puts.map { it.toJson() }),
            "dels" to JsonArray(dels.map(::JsonPrimitive)),
        ),
    )
}

/** changes 하나 — [build]가 null이면 지운 표시 */
data class SyncChange(val id: String, val build: JsonElement?)

data class SyncResponse(val cursor: Long, val changes: List<SyncChange>, val reset: Boolean) {
    companion object {
        /** 서버 응답. 모양이 틀리면 null(아무것도 안 바꾼다). rejected는 synced 계산에 필요 없다(보낸 put은 전부 넣는다) */
        fun parse(el: JsonElement?): SyncResponse? = runCatching {
            val o = el as JsonObject
            SyncResponse(
                cursor = o.getValue("cursor").jsonPrimitive.longOrNull!!,
                changes = (o["changes"] as? JsonArray).orEmpty().map { c ->
                    c as JsonObject
                    val deleted = (c["deleted"] as? JsonPrimitive)?.booleanOrNull == true
                    SyncChange(c.getValue("id").jsonPrimitive.contentOrNull!!, if (deleted) null else c.getValue("build"))
                },
                reset = (o["reset"] as? JsonPrimitive)?.booleanOrNull == true,
            )
        }.getOrNull()
    }
}

/** 로컬 빌드 저장소 상태(BuildStore의 builds·readFailed·corrupt) */
data class LocalBuilds(val builds: List<SavedBuild>, val readFailed: Boolean = false, val corrupt: Boolean = false)

sealed interface Prepared {
    data object Skip : Prepared
    data class Send(val request: SyncRequest, val state: SyncState) : Prepared
}

data class SyncMerge(val puts: List<SavedBuild>, val dels: List<String>)
data class Applied(val merge: SyncMerge, val state: SyncState, val again: Boolean)

/** §3.1 로컬과 synced를 비교해 보낼 것. 깨진 저장소는 "전부 지움"으로 읽지 않고 서버에서 전부 받는다 */
fun prepareSync(local: LocalBuilds, state: SyncState?, userId: String, maxPuts: Int = 200): Prepared {
    val base = state?.takeIf { it.userId == userId } ?: SyncState.fresh(userId)
    if (local.readFailed) return Prepared.Skip
    if (local.corrupt) return Prepared.Send(SyncRequest(0, emptyList(), emptyList()), SyncState.fresh(userId))
    val synced = base.synced.toSet()
    val localIds = local.builds.mapTo(HashSet()) { it.id }
    val pending = local.builds.filter { it.id !in synced }
    return Prepared.Send(
        SyncRequest(base.cursor, pending.take(maxPuts), base.synced.filter { it !in localIds }, more = pending.size > maxPuts),
        base,
    )
}

/** §3.2 응답 → 로컬에 합칠 것과 새 상태. [localNow] = 응답을 받은 뒤 다시 읽은 로컬 id */
fun applySync(state: SyncState, request: SyncRequest, response: SyncResponse, localNow: Set<String>): Applied {
    if (response.reset) return Applied(SyncMerge(emptyList(), emptyList()), SyncState.fresh(state.userId), again = true)
    val before = state.synced.toSet()
    val synced = LinkedHashSet(state.synced)
    request.puts.forEach { synced += it.id } // 거부된 것도 — 무한 재시도 방지
    synced -= request.dels.toSet()

    val puts = mutableListOf<SavedBuild>()
    val dels = mutableListOf<String>()
    for (c in response.changes) {
        if (c.build == null) {
            if (c.id in localNow) dels += c.id
            synced -= c.id
            continue
        }
        val build = (c.build as? JsonObject)?.let(SavedBuild::parse)?.takeIf { it.id == c.id } ?: continue // 이 앱이 못 읽는 빌드
        if (c.id !in localNow && c.id in before) continue // 요청 뒤 사용자가 지움 → 다음 sync가 지운다
        if (c.id !in localNow) puts += build
        synced += c.id
    }
    return Applied(SyncMerge(puts, dels), SyncState(state.userId, response.cursor, synced.toList()), again = request.more)
}
