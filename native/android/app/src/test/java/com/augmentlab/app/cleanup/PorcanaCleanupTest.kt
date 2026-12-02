package com.augmentlab.app.cleanup

import com.augmentlab.core.settings.MemoryKeyValueStore
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PorcanaCleanupTest {
    private val porcana = listOf(
        "databases/RKStorage", "databases/RKStorage-journal", "databases/updates.db", "databases/updates.db-wal",
        "shared_prefs/dev.expo.updates.prefs.xml", "shared_prefs/dev.expo.EASSharedPreferences.xml",
        "shared_prefs/com.google.android.gms.signin.xml",
        "files/.expo-internal/abc/app.bundle", "files/mmkv/mmkv.default",
        "cache/image_manager_disk_cache/x.0", "cache/http-cache/journal",
        // A-42 에뮬레이터 설치본에서 본 것
        "cache/updates.db.lck", "files/dev.expo.modules.core.logging.dev.expo.updates", "files/okhttp/journal",
        "shared_prefs/expo.modules.kotlin.PersistentDataManager.xml", "shared_prefs/WebViewChromiumPrefs.xml",
        "app_webview/Default/Cookies", "cache/WebView/x",
    )
    private val augmentLab = listOf(
        "files/builds:v1", "shared_prefs/augmentlab.xml", "cache/coil3_disk_cache/abc.1", "cache/sentry/env",
        "cache/posthog-disk-queue/q", "app_app_posthog-disk-queue/q", "files/INSTALLATION",
        "databases/other.db",
    )

    private fun fakeDataDir(): File = Files.createTempDirectory("com.porcana").toFile().also { dir ->
        (porcana + augmentLab).forEach { File(dir, it).apply { parentFile.mkdirs(); writeText("x") } }
    }

    @Test fun purgeRemovesOnlyPorcanaPaths() {
        val dir = fakeDataDir()
        assertEquals(emptyList<String>(), PorcanaCleanup.purge(dir))
        porcana.forEach { assertFalse(it, File(dir, it).exists()) }
        augmentLab.forEach { assertTrue(it, File(dir, it).exists()) }
        assertTrue(File(dir, "files").isDirectory && File(dir, "cache").isDirectory)
    }

    @Test fun runOnceSetsFlagAndSkipsAfter() {
        val dir = fakeDataDir()
        val store = MemoryKeyValueStore()
        PorcanaCleanup.runOnce(dir, store) { throw it }
        assertEquals("true", store.get(PorcanaCleanup.FLAG))

        File(dir, "databases/RKStorage").writeText("새로 생긴 파일") // 2회차는 건드리지 않는다
        PorcanaCleanup.runOnce(dir, store) { throw it }
        assertTrue(File(dir, "databases/RKStorage").exists())
    }

    @Test fun freshInstallJustSetsFlag() {
        val store = MemoryKeyValueStore()
        PorcanaCleanup.runOnce(Files.createTempDirectory("empty").toFile(), store) { throw it }
        assertEquals("true", store.get(PorcanaCleanup.FLAG))
    }

    @Test fun failureReportsAndRetriesNextLaunch() {
        val store = MemoryKeyValueStore()
        var reported: Throwable? = null
        val dir = fakeDataDir()
        val dbs = File(dir, "databases").apply { setWritable(false) } // 안의 파일을 못 지운다
        try {
            PorcanaCleanup.runOnce(dir, store) { reported = it }
        } finally {
            dbs.setWritable(true)
        }
        assertTrue(reported!!.message!!.contains("databases/RKStorage"))
        assertNull(store.get(PorcanaCleanup.FLAG))
        assertFalse(File(dir, "files/.expo-internal").exists()) // 나머지는 지워졌다

        PorcanaCleanup.runOnce(dir, store) { throw it }
        assertEquals("true", store.get(PorcanaCleanup.FLAG))
    }
}
