package com.augmentlab.core.data

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** spec data-release.md §2 — 저장소 data/ 15개를 "발행된 릴리스"로 보고 받기·적용·버리기 규칙을 본다 */
class DataReleaseTest {
    private val dataDir = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "data/version.json").isFile }.resolve("data")
    private val blobs: Map<String, ByteArray> = dataDir.listFiles()!!.filter { it.extension == "json" }.associate { it.name to it.readBytes() }
    private val filesDir: File = Files.createTempDirectory("release").toFile()

    private fun manifest(id: String = "abc123def456", edit: (Map<String, ReleaseFile>) -> Map<String, ReleaseFile> = { it }) =
        ReleaseManifest(1, id, files = edit(blobs.mapValues { (_, b) -> ReleaseFile(sha256Hex(b), b.size.toLong(), "/data/v1/${sha256Hex(b)}.json") }))

    private val byPath = blobs.values.associateBy { "/data/v1/${sha256Hex(it)}.json" }
    private fun download(path: String) = byPath[path] ?: error("404 $path")

    private fun installed(build: Int = 19, id: String = "abc123def456"): DataRelease {
        val r = DataRelease(filesDir, build)
        assertTrue(r.commit(r.stage(manifest(id), ::download)!!))
        return r
    }

    @Test fun manifestDecodeIgnoresUnknownFields() {
        val m = ReleaseManifest.parse(
            """{"format":1,"releaseId":"691b5536a1c2","publishedAt":"2026-12-10T04:30:00.000Z","patch":"26.24","ddragonVersion":"16.24.1","new":1,
               "files":{"version.json":{"sha256":"ab","size":3,"path":"/data/v1/ab.json"}}}""",
        )!!
        assertEquals("691b5536a1c2", m.releaseId)
        assertEquals("/data/v1/ab.json", m.files.getValue("version.json").path)
        assertNull(ReleaseManifest.parse("{broken"))
    }

    @Test fun stageCommitLoadBothLocales() {
        assertNull("받기 전엔 번들", DataRelease(filesDir, 19).load(AppLocale.ko))
        installed()
        val next = DataRelease(filesDir, 19) // 다음 실행
        val ko = next.load(AppLocale.ko)!!
        val en = next.load(AppLocale.en)!!
        assertEquals(RepoData.gameData(AppLocale.ko).augments.size, ko.augments.size)
        assertEquals(AppLocale.en, en.locale)
        assertEquals("로케일을 바꿔 다시 읽어도 카운터는 한 번", "1", next.get(DataRelease.BOOTS))
        assertTrue(next.isKnown("abc123def456"))
        assertNull("받은 릴리스는 다시 받지 않는다", next.stage(manifest(), ::download))
    }

    @Test fun hashOrSizeMismatchRejected() {
        val r = DataRelease(filesDir, 19)
        val wrongHash = manifest { m -> m + ("version.json" to m.getValue("version.json").copy(sha256 = "0".repeat(64))) }
        assertNull(r.stage(wrongHash, ::download))
        val wrongSize = manifest { m -> m + ("version.json" to m.getValue("version.json").let { it.copy(size = it.size + 1) }) }
        assertNull(r.stage(wrongSize, ::download))
        assertFalse("임시 폴더가 남지 않는다", File(filesDir, "data-release/abc123def456.tmp").exists())
        assertNull(r.get(DataRelease.ACTIVE))
    }

    @Test fun undecodableReleaseRejected() {
        // 해시는 맞지만 en 증강 파일이 모양이 틀림 → 두 로케일 디코드에서 걸린다
        val broken = "[{\"nope\":1}]".toByteArray()
        val path = "/data/v1/${sha256Hex(broken)}.json"
        val m = manifest { it + ("augments.en.json" to ReleaseFile(sha256Hex(broken), broken.size.toLong(), path)) }
        assertNull(DataRelease(filesDir, 19).stage(m) { if (it == path) broken else download(it) })
    }

    @Test fun pathTraversalAndBadFormatRejected() {
        val r = DataRelease(filesDir, 19)
        assertNull(r.stage(manifest { it + ("../evil.json" to it.getValue("version.json")) }, ::download))
        assertNull(r.stage(manifest().copy(format = 2), ::download))
        assertNull(r.stage(manifest(id = "../x"), ::download))
        assertNull(r.stage(manifest(id = "state"), ::download))
    }

    @Test fun appUpdateDropsRelease() {
        installed(build = 19)
        val updated = DataRelease(filesDir, 20)
        assertNull("새 번들이 이긴다", updated.load(AppLocale.ko))
        assertNull(updated.get(DataRelease.ACTIVE))
        assertFalse(File(filesDir, "data-release/abc123def456").exists())
    }

    @Test fun crashLoopMarksBad() {
        installed()
        assertNotNull(DataRelease(filesDir, 19).load(AppLocale.ko)) // 부팅 1 — 10초 전에 죽음
        assertNotNull(DataRelease(filesDir, 19).load(AppLocale.ko)) // 부팅 2 — 또 죽음
        val third = DataRelease(filesDir, 19)
        assertNull("연속 두 번 죽었으면 번들로", third.load(AppLocale.ko))
        assertEquals("abc123def456", third.get(DataRelease.BAD))
        assertTrue("버린 릴리스는 다시 받지 않는다", third.isKnown("abc123def456"))
    }

    @Test fun runningProcessKeepsItsReleaseAndNextBootPrunes() {
        installed(id = "old000000000")
        val running = DataRelease(filesDir, 19)
        assertNotNull(running.load(AppLocale.ko))
        // 실행 중에 새 릴리스를 받아 둔다(DataUpdater) — 지금 프로세스는 로케일을 바꿔도 옛 것
        val updater = DataRelease(filesDir, 19)
        assertTrue(updater.commit(updater.stage(manifest("new000000000"), ::download)!!))
        updater.markHealthy()
        assertEquals("0", updater.get(DataRelease.BOOTS))
        assertNotNull(running.load(AppLocale.en))
        assertTrue(File(filesDir, "data-release/old000000000").exists())

        File(filesDir, "data-release/leftover.tmp").mkdirs()
        assertNotNull(DataRelease(filesDir, 19).load(AppLocale.ko)) // 다음 실행
        assertEquals(listOf("new000000000", "state"), File(filesDir, "data-release").list()!!.sorted())
    }

    @Test fun brokenFileOnDiskFallsBackToBundle() {
        installed()
        File(filesDir, "data-release/abc123def456/augments.ko.json").writeText("{broken")
        val r = DataRelease(filesDir, 19)
        assertNull(r.load(AppLocale.ko))
        assertNull(r.get(DataRelease.ACTIVE))
        assertFalse(File(filesDir, "data-release/abc123def456").exists())
    }
}
