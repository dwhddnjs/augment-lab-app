package com.augmentlab.core.storage

import com.augmentlab.core.settings.MemoryKeyValueStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** 동기화(A-72)가 쓰는 merge·corrupt (spec sync.md §3.1·§3.3) */
class BuildStoreMergeTest {
    private val disk = MemoryKeyValueStore()
    private fun b(id: String, at: String) = SavedBuild(id = id, championId = "Ahri", augmentIds = listOf("a1"), itemIds = emptyList(), createdAt = at)
    private val onDiskIds get() = Json.parseToJsonElement(disk.values[BuildStore.KEY]!!).jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content }

    @Test fun mergeKeepsIdAndDateSortsAndSkipsExisting() {
        disk.values[BuildStore.KEY] = Builds.stringify(listOf(b("old", "2026-01-02T00:00:00.000Z"), b("gone", "2026-01-01T00:00:00.000Z")))
        val store = BuildStore(disk)
        store.merge(
            puts = listOf(b("new", "2026-03-01T00:00:00.000Z"), b("mid", "2026-02-01T00:00:00.000Z"), b("old", "2099-01-01T00:00:00.000Z"), b("new", "2026-03-01T00:00:00.000Z")),
            dels = listOf("gone", "unknown"),
        )
        assertEquals("최신순·id 그대로·중복 없음", listOf("new", "mid", "old"), store.builds!!.map { it.id })
        assertEquals("이미 있던 빌드는 덮어쓰지 않는다", "2026-01-02T00:00:00.000Z", store.get("old")!!.createdAt)
        assertEquals(listOf("new", "mid", "old"), onDiskIds)
    }

    @Test fun mergeNothingDoesNotWrite() {
        val store = BuildStore(disk)
        store.merge(emptyList(), listOf("none"))
        assertNull("바뀔 게 없으면 파일을 안 만든다", disk.values[BuildStore.KEY])
    }

    @Test fun mergeRollsBackOnWriteFailure() {
        val store = BuildStore(disk)
        store.load()
        disk.failWrites = true
        assertThrows(Exception::class.java) { store.merge(listOf(b("x", "2026-01-01T00:00:00.000Z")), emptyList()) }
        assertEquals(0, store.builds!!.size)
    }

    @Test fun mergeRefusesWhenUnreadable() {
        disk.failReads = true
        val store = BuildStore(disk)
        store.load()
        assertThrows(BuildStoreUnreadable::class.java) { store.merge(listOf(b("x", "2026-01-01T00:00:00.000Z")), emptyList()) }
    }

    @Test fun corruptOnlyForBrokenJson() {
        for ((raw, corrupt) in listOf(null to false, "" to false, "[]" to false, "{broken" to true, "{\"a\":1}" to true)) {
            val d = MemoryKeyValueStore(if (raw == null) emptyMap() else mapOf(BuildStore.KEY to raw))
            val store = BuildStore(d)
            store.load()
            assertEquals("raw=$raw", corrupt, store.corrupt)
        }
    }

    @Test fun mergeRepairsCorrupt() {
        disk.values[BuildStore.KEY] = "{broken"
        val store = BuildStore(disk)
        store.load()
        assertTrue(store.corrupt)
        store.merge(listOf(b("x", "2026-01-01T00:00:00.000Z")), emptyList())
        assertFalse(store.corrupt)
        assertEquals(listOf("x"), onDiskIds)
    }
}
