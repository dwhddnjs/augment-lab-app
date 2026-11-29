package com.augmentlab.core.storage

import com.augmentlab.core.headliners.SkillKey
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put

/** 게임 모드. 칼바람만 남았다(아레나·클래식 제거). RN `GameMode`(build-storage) 그대로. */
enum class GameMode(val id: String) {
    Aram("aram");

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/** 빌드에 남긴 이번 판 헤드라이너. 모르는 id·스티커도 그대로 둔다(spec storage.md §2.1). */
data class BuildHeadliner(val id: String, val skills: List<SkillKey> = emptyList(), val stickers: List<String> = emptyList()) {
    fun toJson() = buildJsonObject {
        put("id", id)
        put("skills", JsonArray(skills.map { JsonPrimitive(it.id) }))
        put("stickers", JsonArray(stickers.map(::JsonPrimitive)))
    }

    companion object {
        /** RN `parseBuildHeadliner`. 라우트 파라미터·백업 복원도 이걸 거친다. 깨진 값이면 null(빌드는 산다). */
        fun parse(json: JsonElement?): BuildHeadliner? {
            val o = json as? JsonObject ?: return null
            val id = o["id"].string ?: return null
            return BuildHeadliner(id, o["skills"].strings.mapNotNull(SkillKey::of), o["stickers"].strings)
        }
    }
}

/** 저장된 빌드(spec storage.md §2). 값이 없는 선택 필드는 쓸 때 키째 생략한다. */
data class SavedBuild(
    val id: String,
    val mode: GameMode = GameMode.Aram,
    val championId: String,
    /** 얻은 증강 id. 전환 증강 자체는 빠지고 그걸로 얻은 증강이 들어간다. */
    val augmentIds: List<String>,
    /** augmentIds 중 전환으로 얻은 것. 도입 전 빌드·커스텀 빌드에는 없다. */
    val transmutedIds: List<String>? = null,
    /** 0–6개 */
    val itemIds: List<String>,
    val headliner: BuildHeadliner? = null,
    /** 커스텀 화면에서 만든 빌드 */
    val custom: Boolean = false,
    /** ISO 8601 (`2026-08-20T00:00:00.000Z`) */
    val createdAt: String,
    /** 모르는 필드 — 미래 버전이 쓴 값이 다음 저장에서 지워지지 않게 그대로 다시 쓴다. */
    internal val extra: Map<String, JsonElement> = emptyMap(),
) {
    fun toJson() = JsonObject(
        buildMap {
            put("id", JsonPrimitive(id))
            put("mode", JsonPrimitive(mode.id))
            put("championId", JsonPrimitive(championId))
            put("augmentIds", JsonArray(augmentIds.map(::JsonPrimitive)))
            transmutedIds?.let { put("transmutedIds", JsonArray(it.map(::JsonPrimitive))) }
            put("itemIds", JsonArray(itemIds.map(::JsonPrimitive)))
            headliner?.let { put("headliner", it.toJson()) }
            if (custom) put("custom", JsonPrimitive(true))
            put("createdAt", JsonPrimitive(createdAt))
            extra.forEach { (k, v) -> putIfAbsent(k, v) }
        },
    )

    companion object {
        private val knownKeys = setOf("id", "mode", "championId", "augmentIds", "transmutedIds", "itemIds", "headliner", "custom", "createdAt")

        /** RN `parseBuilds`의 항목 하나. 남기는 조건을 못 넘으면 null. */
        internal fun parse(o: JsonObject): SavedBuild? {
            // mode: 없음·falsy·classic → aram. 그 밖의 모르는 값(아레나 등)은 버린다.
            val m = o["mode"]
            val mode = if (m == null || m.isFalsy || m.string == "classic") GameMode.Aram else GameMode.of(m.string) ?: return null
            val augmentIds = o["augmentIds"] as? JsonArray ?: return null
            val itemIds = o["itemIds"] as? JsonArray ?: return null
            // ponytail: 배열 원소 타입은 RN도 보지 않는다. 여기선 문자열만 남기므로 비문자 원소(깨진 데이터)는 다음 저장에서 빠진다.
            return SavedBuild(
                id = o["id"].string ?: return null,
                mode = mode,
                championId = o["championId"].string ?: return null,
                augmentIds = augmentIds.strings,
                transmutedIds = (o["transmutedIds"] as? JsonArray)?.strings,
                itemIds = itemIds.strings,
                headliner = BuildHeadliner.parse(o["headliner"]),
                custom = (o["custom"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true,
                createdAt = o["createdAt"].string ?: return null,
                extra = o.filterKeys { it !in knownKeys },
            )
        }
    }
}

object Builds {
    /**
     * RN `parseBuilds`. 항목 단위로 거른다 — 목록 전체를 버리면 다음 저장이 나머지 빌드를 덮어써 지운다.
     * 백업 복원 확인 다이얼로그의 개수도 이걸로 센다.
     */
    fun parse(raw: String?): List<SavedBuild> {
        if (raw.isNullOrEmpty()) return emptyList()
        val items = runCatching { Json.parseToJsonElement(raw) }.getOrNull() as? JsonArray ?: return emptyList()
        return items.mapNotNull { (it as? JsonObject)?.let(SavedBuild::parse) }
    }

    /** 디스크·백업에 쓸 JSON 문자열 */
    fun stringify(builds: List<SavedBuild>): String = JsonArray(builds.map { it.toJson() }).toString()

    /** createdAt 문자열 내림차순(최신 먼저) */
    fun sortedDesc(builds: List<SavedBuild>) = builds.sortedByDescending { it.createdAt }

    /** RN `generateId`: base36 밀리초 + `-` + base36 6자 (예: `mf3k2x1a-4h7k2p`) */
    fun generateId(nowMs: Long, rng: Random = Random.Default): String {
        val digits = "0123456789abcdefghijklmnopqrstuvwxyz"
        return nowMs.toString(36) + "-" + String(CharArray(6) { digits[rng.nextInt(digits.length)] })
    }

    private val iso = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    /** JS `toISOString()` — UTC, 밀리초 3자리 */
    fun isoString(ms: Long): String = iso.format(Instant.ofEpochMilli(ms))
}

// 느슨한 JSON 읽기 — 타입이 틀리면 null/빈 값(RN `typeof` 검사와 같다)
private val JsonElement?.string get() = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
private val JsonElement?.strings get() = (this as? JsonArray)?.mapNotNull { it.string }.orEmpty()

/** JS falsy: null · false · 0 · "" */
private val JsonElement.isFalsy
    get() = this is JsonNull || (this is JsonPrimitive && if (isString) content.isEmpty() else booleanOrNull == false || doubleOrNull == 0.0)
