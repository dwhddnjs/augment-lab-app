package com.augmentlab.core.backup

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.MemoryKeyValueStore
import com.augmentlab.core.settings.ThemePreference
import com.augmentlab.core.storage.BuildStore
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** RN `scripts/check-backup.ts` 1–5 + RN 골든 직렬화 + 적용·초기화·내보내기 정리. */
class BackupTest {
    private val builds = """[{"id":"a","mode":"aram","championId":"Ahri","augmentIds":[],"itemIds":[],"createdAt":"2026-08-20T00:00:00.000Z"},""" +
        """{"id":"b","mode":"aram","championId":"Jinx","augmentIds":[],"itemIds":[],"createdAt":"2026-08-19T00:00:00.000Z"}]"""
    private val exportedAt = "2026-08-20T09:30:00.000Z"

    // 1. 라운드트립 — 저장한 문자열이 그대로 돌아온다.
    @Test fun roundTrip() {
        val data = mapOf("builds:v1" to builds, "theme:v1" to "dark", "locale:v1" to "ko")
        assertEquals(BackupFile(exportedAt, data), Backup.parse(Backup.serialize(data, exportedAt)))
    }

    /** 기대값 = RN `serializeBackup` 출력(2026-12-01 npx tsx). 제어 문자·한글·DEL·U+2028 이스케이프까지 같다. */
    @Test fun serializeMatchesRN() {
        val tricky = "[{\"id\":\"a\",\"note\":\"x/y\\n\\u0001한글\t\u0001\u001f\u007f \"}]"
        assertEquals(
            "{\n  \"app\": \"augment-lab\",\n  \"version\": 1,\n  \"exportedAt\": \"2026-08-20T09:30:00.000Z\",\n  \"data\": {\n" +
                "    \"builds:v1\": \"[{\\\"id\\\":\\\"a\\\",\\\"note\\\":\\\"x/y\\\\n\\\\u0001한글\\t\\u0001\\u001f\u007f \\\"}]\",\n" +
                "    \"theme:v1\": \"dark\",\n    \"locale:v1\": \"ko\"\n  }\n}",
            Backup.serialize(mapOf("builds:v1" to tricky, "theme:v1" to "dark", "locale:v1" to "ko"), exportedAt),
        )
        assertEquals(
            "{\n  \"app\": \"augment-lab\",\n  \"version\": 1,\n  \"exportedAt\": \"\",\n  \"data\": {}\n}",
            Backup.serialize(emptyMap(), ""),
        )
    }

    // 2. 파일명은 로컬 날짜 — UTC로 자르면 KST 새벽에 하루 전이 된다.
    @Test fun fileNameUsesLocalDate() {
        val seoul = ZoneId.of("Asia/Seoul")
        val ms = LocalDateTime.of(2026, 8, 20, 4, 57).atZone(seoul).toInstant().toEpochMilli()
        assertEquals("augment-lab-2026-08-20.alab", Backup.fileName(ms, seoul))
        assertEquals("augment-lab-2026-08-19.alab", Backup.fileName(ms, ZoneId.of("UTC")))
    }

    // 3·4. 일부 키만 있어도 통과, 화이트리스트 밖 키·문자열 아닌 값은 버린다.
    @Test fun partialAndUnknownKeys() {
        val partial = Backup.parse(Backup.serialize(mapOf("locale:v1" to "en"), exportedAt))
        assertEquals(mapOf("locale:v1" to "en"), partial.data)
        assertNull(partial.data["builds:v1"])

        val extra = Backup.parse("""{"app":"augment-lab","version":1,"data":{"locale:v1":"ko","session:v9":"secret-token","theme:v1":3}}""")
        assertEquals(mapOf("locale:v1" to "ko"), extra.data)
        assertEquals("", extra.exportedAt)
        assertEquals(mapOf("locale:v1" to "ko"), Backup.parse("""{"app":"augment-lab","version":1.0,"data":{"locale:v1":"ko"}}""").data)
    }

    // 5. 거부 케이스 — 전부 저장소를 건드리기 전에 막힌다.
    @Test fun rejects() = listOf(
        "{ not json" to BackupError.NotJson,
        "[1,2,3]" to BackupError.NotObject,
        "\"str\"" to BackupError.NotObject,
        """{"app":"other","version":1,"data":{}}""" to BackupError.NotAugmentLab,
        """{"version":1,"data":{}}""" to BackupError.NotAugmentLab,
        """{"app":"augment-lab","version":2,"data":{}}""" to BackupError.UnsupportedVersion,
        """{"app":"augment-lab","version":"1","data":{}}""" to BackupError.UnsupportedVersion,
        """{"app":"augment-lab","version":1}""" to BackupError.NoData,
        """{"app":"augment-lab","version":1,"data":[]}""" to BackupError.NoData,
        """{"app":"augment-lab","version":1,"data":null}""" to BackupError.NoData,
        """{"app":"augment-lab","version":1,"data":{"builds:v1":"{oops"}}""" to BackupError.BuildsCorrupt,
        """{"app":"augment-lab","version":1,"data":{"builds:v1":"{\"a\":1}"}}""" to BackupError.BuildsCorrupt,
    ).forEach { (bad, code) ->
        assertEquals(bad, code, assertThrows(BackupParseException::class.java) { Backup.parse(bad) }.error)
    }

    private fun storage(files: MemoryKeyValueStore, prefs: MemoryKeyValueStore): Triple<BackupStorage, BuildStore, AppSettings> {
        val b = BuildStore(files).also { it.load() }
        val s = AppSettings(prefs, listOf("ko-KR"))
        return Triple(BackupStorage(files, prefs, b, s), b, s)
    }

    /** 교체(병합 아님) — 파일에 없는 키는 지우고, 백업 밖 키(리뷰 플래그)는 그대로, 저장소를 다시 읽는다. */
    @Test fun applyReplacesAndReloads() {
        val files = MemoryKeyValueStore()
        val prefs = MemoryKeyValueStore(mapOf("theme:v1" to "dark", "locale:v1" to "ko", "review:requested" to "1"))
        val (s, b, settings) = storage(files, prefs)
        assertEquals(ThemePreference.dark, settings.theme)

        s.apply(Backup.parse(Backup.serialize(mapOf("builds:v1" to builds, "locale:v1" to "en"), exportedAt)))
        assertEquals(mapOf("builds:v1" to builds), files.values)
        assertEquals(mapOf("locale:v1" to "en", "review:requested" to "1"), prefs.values)
        assertEquals(listOf("a", "b"), b.builds?.map { it.id })
        assertEquals(ThemePreference.system, settings.theme)
        assertEquals(AppLocale.en, settings.locale)
    }

    @Test fun resetRemovesBackupKeysOnly() {
        val files = MemoryKeyValueStore(mapOf("builds:v1" to builds))
        val prefs = MemoryKeyValueStore(mapOf("theme:v1" to "dark", "locale:v1" to "en", "review:requested" to "1"))
        val (s, b, settings) = storage(files, prefs)
        s.reset()
        assertEquals(emptyMap<String, String>(), files.values)
        assertEquals(mapOf("review:requested" to "1"), prefs.values)
        assertEquals(emptyList<Any>(), b.builds)
        assertEquals(ThemePreference.system, settings.theme)
        assertEquals(AppLocale.ko, settings.locale) // 기기 언어로
    }

    /** 내보낼 땐 걸러진 빌드(아레나 등)를 빼고 최신순으로 정리한 목록을 담는다. */
    @Test fun exportCleansBuilds() {
        val raw = """[{"id":"old","mode":"aram","championId":"Ahri","augmentIds":[],"itemIds":[],"createdAt":"2026-08-18T00:00:00.000Z"},""" +
            """{"id":"arena","mode":"arena","championId":"Jinx","augmentIds":[],"itemIds":[],"createdAt":"2026-08-21T00:00:00.000Z"},""" +
            """{"id":"new","mode":"aram","championId":"Jinx","augmentIds":[],"itemIds":[],"createdAt":"2026-08-20T00:00:00.000Z"}]"""
        val (s, _, _) = storage(MemoryKeyValueStore(mapOf("builds:v1" to raw)), MemoryKeyValueStore(mapOf("theme:v1" to "dark")))
        val file = Backup.parse(s.exportText(0))
        assertEquals("1970-01-01T00:00:00.000Z", file.exportedAt)
        assertEquals(setOf("builds:v1", "theme:v1"), file.data.keys)
        val ids = Regex("\"id\":\"(\\w+)\"").findAll(file.data.getValue("builds:v1")).map { it.groupValues[1] }.toList()
        assertEquals(listOf("new", "old"), ids)
    }
}
