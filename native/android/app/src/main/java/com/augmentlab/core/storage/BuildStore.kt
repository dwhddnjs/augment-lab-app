package com.augmentlab.core.storage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.augmentlab.core.settings.KeyValueStore
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray

/** 키 하나 = 파일 하나. `builds:v1`처럼 커질 수 있는 값을 원자적으로 쓴다(storage.md §1). 앱은 `context.filesDir`을 넘긴다. */
class FileKeyValueStore(private val directory: File) : KeyValueStore {
    private fun file(key: String) = File(directory, key)

    override fun get(key: String): String? = file(key).takeIf { it.exists() }?.readText()

    /** 임시 파일에 쓰고 바꿔 끼운다 — 쓰다 죽어도 이전 파일이 남는다. */
    override fun set(key: String, value: String) {
        directory.mkdirs()
        val tmp = File.createTempFile(key.replace(':', '_'), ".tmp", directory)
        try {
            tmp.writeText(value)
            Files.move(tmp.toPath(), file(key).toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            tmp.delete()
        }
    }

    override fun remove(key: String) {
        file(key).delete()
    }
}

/** 지난 읽기가 실패한 채로 쓰면 빈 목록으로 디스크를 덮어쓴다 → 쓰기를 막는다. */
class BuildStoreUnreadable : Exception("build storage unreadable")

/**
 * 저장된 빌드 목록(RN `build-storage` + `useBuilds`). 앱 루트에서 하나 만들어 넘긴다. 메인 스레드에서만 부른다.
 * 화면은 `builds`를 읽고(Compose 스냅샷 상태라 바뀌면 다시 그린다), 로드 전(null)이면 `load()`를 부른다.
 */
class BuildStore(
    private val store: KeyValueStore,
    private val now: () -> Long = System::currentTimeMillis,
    private val rng: Random = Random.Default,
) {
    /** 최신순. null = 아직 디스크에서 읽기 전. */
    var builds by mutableStateOf<List<SavedBuild>?>(null)
        private set

    /** 디스크를 못 읽어 빈 목록으로 폴백한 상태(깨진 JSON은 아니다 — 그건 다음 저장이 덮어쓴다) */
    var readFailed = false
        private set

    /** 원문이 있는데 JSON 배열로 안 읽힘(깨진 JSON). `"[]"`는 아니다 — 동기화가 "전부 지움"으로 읽지 않게(spec sync.md §3.1) */
    var corrupt = false
        private set

    /** RN `readAll`. 캐시가 있으면 그대로. 읽기 예외(저장소 오류)면 빈 목록 + readFailed. */
    fun load(): List<SavedBuild> {
        builds?.let { return it }
        val loaded = try {
            val raw = store.get(KEY)
            corrupt = !raw.isNullOrEmpty() && runCatching { Json.parseToJsonElement(raw) }.getOrNull() !is JsonArray
            Builds.sortedDesc(Builds.parse(raw)).also { readFailed = false }
        } catch (_: Exception) {
            readFailed = true
            emptyList()
        }
        builds = loaded
        return loaded
    }

    /** 디스크에서 다시 읽는다(백업 복원·데이터 초기화 뒤). */
    fun reload() {
        builds = null
        load()
    }

    fun get(id: String): SavedBuild? = load().firstOrNull { it.id == id }

    /** 새 빌드를 저장한다. id·createdAt은 여기서 만든다. 쓰기에 실패하면 목록을 되돌리고 던진다. */
    fun save(
        championId: String,
        augmentIds: List<String>,
        itemIds: List<String>,
        transmutedIds: List<String>? = null,
        headliner: BuildHeadliner? = null,
        custom: Boolean = false,
    ): SavedBuild {
        val ms = now()
        val build = SavedBuild(
            id = Builds.generateId(ms, rng), championId = championId, augmentIds = augmentIds, transmutedIds = transmutedIds,
            itemIds = itemIds, headliner = headliner, custom = custom, createdAt = Builds.isoString(ms),
        )
        val before = readForWrite()
        commit(Builds.sortedDesc(listOf(build) + before), rollback = before)
        return build
    }

    fun remove(id: String) {
        val before = readForWrite()
        commit(before.filter { it.id != id }, rollback = before)
    }

    /**
     * 서버에서 온 빌드를 **id·createdAt 그대로** 넣고(이미 있으면 건너뜀) [dels]를 뺀 뒤 최신순으로 한 번에 쓴다(spec sync.md §3.3).
     * [save]는 새 id를 만들어서 이 용도로 못 쓴다. 바뀔 게 없으면 쓰지 않는다. 실패하면 되돌리고 던진다.
     */
    fun merge(puts: List<SavedBuild>, dels: List<String>) {
        if (puts.isEmpty() && dels.isEmpty()) return
        val before = readForWrite()
        val gone = dels.toSet()
        val kept = before.filter { it.id !in gone }
        val have = kept.mapTo(HashSet()) { it.id }
        val added = puts.filter { have.add(it.id) }
        if (added.isEmpty() && kept.size == before.size) return
        commit(Builds.sortedDesc(kept + added), rollback = before)
    }

    /** 지난 읽기가 실패했으면 다시 읽고, 또 실패하면 던진다. */
    private fun readForWrite(): List<SavedBuild> {
        if (readFailed) builds = null
        val current = load()
        if (readFailed) throw BuildStoreUnreadable()
        return current
    }

    /** 목록을 먼저 바꾸고 쓴다. 실패하면 되돌린다 — 안 그러면 껐다 켜면 사라지는(또는 되살아나는) 빌드가 생긴다. */
    private fun commit(next: List<SavedBuild>, rollback: List<SavedBuild>) {
        builds = next
        try {
            store.set(KEY, Builds.stringify(next))
            corrupt = false
        } catch (e: Exception) {
            builds = rollback
            throw e
        }
    }

    companion object {
        const val KEY = "builds:v1"
    }
}
