package com.augmentlab.core.storage

import com.augmentlab.core.headliners.SkillKey
import com.augmentlab.core.settings.MemoryKeyValueStore
import java.nio.file.Files
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** RN `scripts/check-build-storage.ts` 항목 + 네이티브 쪽 안전장치(읽기 실패·모르는 필드·디스크 파일). */
class BuildStoreTest {
    private val disk = MemoryKeyValueStore()
    private val onDisk get() = Json.parseToJsonElement(disk.values[BuildStore.KEY] ?: "[]").jsonArray

    private fun s(v: String) = JsonPrimitive(v)
    private fun arr(vararg v: JsonElement) = JsonArray(v.toList())
    private fun at(date: String) = mapOf("createdAt" to s(date))

    private fun draft(id: String, extra: Map<String, JsonElement> = emptyMap()) = JsonObject(
        mapOf("id" to s(id), "mode" to s("aram"), "championId" to s("Garen"), "augmentIds" to arr(s("a1")), "itemIds" to arr(s("i1"))) + extra,
    )

    private fun put(vararg items: JsonObject) {
        disk.values[BuildStore.KEY] = JsonArray(items.toList()).toString()
    }

    private fun save(store: BuildStore, headliner: BuildHeadliner? = null, augmentIds: List<String> = listOf("a1"), transmutedIds: List<String>? = null) =
        store.save("Garen", augmentIds, listOf("i1"), transmutedIds, headliner)

    // 1–4. 저장·삭제와 쓰기 실패 롤백
    @Test fun saveRemoveAndRollback() {
        val store = BuildStore(disk)
        val first = save(store)
        assertEquals(1, store.builds?.size)
        assertEquals(1, onDisk.size)

        disk.failWrites = true
        assertThrows(Exception::class.java) { save(store) }
        assertEquals("실패한 저장은 목록에 남지 않는다(유령 빌드 없음)", 1, store.builds?.size)
        assertEquals(1, onDisk.size)

        assertThrows(Exception::class.java) { store.remove(first.id) }
        assertEquals("실패한 삭제는 목록에서 지워지지 않는다", 1, store.builds?.size)
        assertEquals(1, onDisk.size)
        disk.failWrites = false

        store.remove(first.id)
        assertEquals(0, store.builds?.size)
        assertEquals(0, onDisk.size)
    }

    // 5. 아레나는 걸러지고 클래식은 칼바람으로 산다
    @Test fun removedModes() {
        put(
            draft("old-arena", mapOf("mode" to s("arena")) + at("2026-08-01T00:00:00.000Z")),
            draft("old-classic", mapOf("mode" to s("classic")) + at("2026-08-03T00:00:00.000Z")),
            draft("keep", at("2026-08-02T00:00:00.000Z")),
        )
        val store = BuildStore(disk)
        store.reload()
        assertEquals(listOf("old-classic", "keep"), store.builds?.map { it.id })
        assertEquals(GameMode.Aram, store.builds?.first()?.mode)
    }

    // 6. 깨진 항목 하나가 전체를 날리지 않는다 + 다음 저장 후 생존
    @Test fun brokenItemsDropAlone() {
        val items = listOf(
            draft("no-date"),
            draft("future", mapOf("mode" to s("swarm")) + at("2026-08-03T00:00:00.000Z")),
            JsonObject(draft("legacy", at("2026-08-04T00:00:00.000Z")) - "mode"),
            draft("falsy", mapOf("mode" to s("")) + at("2026-08-01T00:00:00.000Z")),
            draft("zero", mapOf("mode" to JsonPrimitive(0)) + at("2026-08-01T00:00:00.000Z")),
            draft("keep", at("2026-08-02T00:00:00.000Z")),
        )
        disk.values[BuildStore.KEY] = "[null, 3, \"x\", [], " + items.joinToString(", ") + "]"
        val store = BuildStore(disk)
        assertEquals(
            listOf("legacy", "keep", "falsy", "zero"),
            store.load().map { it.id },
        )
        assertTrue(store.load().all { it.mode == GameMode.Aram })
        save(store)
        assertEquals("다음 저장이 살아남은 빌드를 지우지 않는다", 5, onDisk.size)
    }

    // 7. 복원 확인 다이얼로그 개수
    @Test fun parseCounts() {
        val oldBackup = JsonArray(
            listOf(
                draft("old-arena", mapOf("mode" to s("arena")) + at("2026-08-01T00:00:00.000Z")),
                draft("old-classic", mapOf("mode" to s("classic")) + at("2026-08-03T00:00:00.000Z")),
                draft("keep", at("2026-08-02T00:00:00.000Z")),
            ),
        ).toString()
        assertEquals(2, Builds.parse(oldBackup).size)
        assertTrue(Builds.parse(null).isEmpty())
        assertTrue(Builds.parse("").isEmpty())
        assertTrue(Builds.parse("{oops").isEmpty())
        assertTrue(Builds.parse("{\"a\":1}").isEmpty())
    }

    // 8. 헤드라이너는 저장·재로드 후 그대로
    @Test fun headlinerSurvivesReload() {
        val headliner = BuildHeadliner("pentakill", listOf(SkillKey.Q, SkillKey.R))
        val saved = save(BuildStore(disk), headliner = headliner)
        assertEquals(headliner, BuildStore(disk).get(saved.id)?.headliner)
    }

    // 9. 깨진 헤드라이너여도 빌드는 산다, 모르는 id·스티커 보존
    @Test fun brokenHeadliner() {
        val d = at("2026-08-02T00:00:00.000Z")
        val raw = JsonArray(
            listOf(
                draft("text", d + ("headliner" to s("oops"))),
                draft("no-id", d + ("headliner" to JsonObject(mapOf("id" to JsonPrimitive(3))))),
                draft(
                    "future",
                    d + ("headliner" to JsonObject(mapOf("id" to s("future-band"), "skills" to arr(s("q"), s("x"), JsonPrimitive(1)), "stickers" to arr(s("ahri"), JsonPrimitive(2))))),
                ),
                draft("older", d),
            ),
        ).toString()
        val parsed = Builds.parse(raw)
        assertEquals(listOf("text", "no-id", "future", "older"), parsed.map { it.id })
        assertEquals(listOf(null, null, BuildHeadliner("future-band", listOf(SkillKey.Q), listOf("ahri")), null), parsed.map { it.headliner })
    }

    // 10. 전환 표시 유지·필터
    @Test fun transmutedIds() {
        val saved = save(BuildStore(disk), augmentIds = listOf("a1", "a2"), transmutedIds = listOf("a2"))
        assertEquals(listOf("a2"), BuildStore(disk).get(saved.id)?.transmutedIds)

        val d = at("2026-08-02T00:00:00.000Z")
        val raw = JsonArray(
            listOf(draft("str", d + ("transmutedIds" to s("a1"))), draft("mixed", d + ("transmutedIds" to arr(s("a1"), JsonPrimitive(2))))),
        ).toString()
        assertEquals(listOf(null, listOf("a1")), Builds.parse(raw).map { it.transmutedIds })
    }

    // 읽기 예외 → 빈 목록, 쓰기는 막혀 디스크가 덮이지 않는다. 다시 읽히면 기존 빌드 위에 쓴다.
    @Test fun unreadableBlocksWrite() {
        put(draft("keep", at("2026-08-02T00:00:00.000Z")))
        disk.failReads = true
        val store = BuildStore(disk)
        assertTrue(store.load().isEmpty())
        assertTrue(store.readFailed)
        assertThrows(BuildStoreUnreadable::class.java) { save(store) }
        assertThrows(BuildStoreUnreadable::class.java) { store.remove("keep") }
        assertEquals("빈 목록으로 디스크를 덮어쓰지 않는다", 1, onDisk.size)

        disk.failReads = false
        save(store)
        assertEquals(2, onDisk.size)
        assertFalse(store.readFailed)
    }

    // 모르는 필드·선택 필드 생략·custom
    @Test fun writeShape() {
        put(draft("keep", at("2026-08-02T00:00:00.000Z") + mapOf("rating" to JsonPrimitive(5), "custom" to s("yes"))))
        val store = BuildStore(disk, now = { 1_787_184_000_125 })
        val saved = store.save("Ahri", emptyList(), emptyList(), custom = true)
        assertEquals("2026-08-20T00:00:00.125Z", saved.createdAt)
        assertEquals(listOf(saved.id, "keep"), store.builds?.map { it.id })

        val new = onDisk[0].jsonObject
        val old = onDisk[1].jsonObject
        assertEquals("없는 선택 필드는 키째 생략", setOf("id", "mode", "championId", "augmentIds", "itemIds", "custom", "createdAt"), new.keys)
        assertEquals(JsonPrimitive(true), new["custom"])
        assertEquals("모르는 필드는 다음 저장에서도 남는다", JsonPrimitive(5), old["rating"])
        assertNull("custom은 정확히 true일 때만", old["custom"])
    }

    @Test fun idAndDateFormat() {
        val id = Builds.generateId(1_755_648_000_000)
        assertTrue(id, Regex("mej7hmo0-[0-9a-z]{6}").matches(id))
        assertEquals("2026-08-20T00:00:00.000Z", Builds.isoString(1_787_184_000_000))
    }

    @Test fun fileStore() {
        val dir = Files.createTempDirectory("builds").toFile()
        try {
            val file = FileKeyValueStore(dir.resolve("nested"))
            assertNull(file.get(BuildStore.KEY))
            file.set(BuildStore.KEY, "[]")
            file.set(BuildStore.KEY, "[1]")
            assertEquals("[1]", file.get(BuildStore.KEY))
            assertEquals("임시 파일이 남지 않는다", listOf(BuildStore.KEY), dir.resolve("nested").list()!!.toList())
            file.remove(BuildStore.KEY)
            file.remove(BuildStore.KEY)
            assertNull(file.get(BuildStore.KEY))
        } finally {
            dir.deleteRecursively()
        }
    }
}
