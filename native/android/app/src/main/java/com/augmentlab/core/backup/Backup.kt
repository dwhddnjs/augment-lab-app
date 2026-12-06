package com.augmentlab.core.backup

import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.KeyValueStore
import com.augmentlab.core.settings.LocaleStore
import com.augmentlab.core.settings.ThemePreference
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.core.storage.Builds
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * .alab 백업 형식 (RN `src/lib/backup-format.ts`). spec/storage.md §3.
 * 값은 저장소 원문 문자열을 그대로 담는다 — 빌드 스키마를 다시 정의하지 않는다.
 */
object Backup {
    /** 백업·복원·초기화 대상 키. 캐시(이미지 프리웜)·리뷰 요청 플래그 등은 제외. 순서 = 파일 안 순서. */
    val KEYS = listOf(BuildStore.KEY, ThemePreference.KEY, LocaleStore.KEY)

    private const val APP_ID = "augment-lab"
    private const val FORMAT_VERSION = 1

    /** RN `JSON.stringify(file, null, 2)`와 바이트까지 같다. data는 `KEYS` 순서. */
    fun serialize(data: Map<String, String>, exportedAt: String): String {
        val entries = KEYS.mapNotNull { k -> data[k]?.let { "    ${quote(k)}: ${quote(it)}" } }
        val body = if (entries.isEmpty()) "{}" else entries.joinToString(",\n", "{\n", "\n  }")
        return "{\n  \"app\": ${quote(APP_ID)},\n  \"version\": $FORMAT_VERSION,\n  \"exportedAt\": ${quote(exportedAt)},\n  \"data\": $body\n}"
    }

    /** JSON 문자열 따옴표 — 이스케이프 규칙이 JS `JSON.stringify`와 같다(테스트로 확인). */
    private fun quote(s: String) = JsonPrimitive(s).toString()

    /** `augment-lab-2026-08-20.alab`. 사용자가 보는 값이라 UTC가 아니라 기기 로컬 날짜(KST 새벽에 하루 전이 되지 않게). */
    fun fileName(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        "augment-lab-${Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()}.alab"

    /**
     * .alab 텍스트를 검증해 읽는다. 우리 파일이 아니거나 손상됐으면 [BackupParseException] —
     * 호출부는 실패 문구만 띄우고 저장소는 건드리지 않는다.
     */
    fun parse(text: String): BackupFile {
        val raw = try { Json.parseToJsonElement(text) } catch (_: Exception) { fail(BackupError.NotJson) }
        val file = raw as? JsonObject ?: fail(BackupError.NotObject)
        if ((file["app"] as? JsonPrimitive)?.takeIf { it.isString }?.content != APP_ID) fail(BackupError.NotAugmentLab)
        if ((file["version"] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull != FORMAT_VERSION.toDouble()) fail(BackupError.UnsupportedVersion)
        val source = file["data"] as? JsonObject ?: fail(BackupError.NoData)

        // 화이트리스트 밖 키·문자열이 아닌 값은 버린다(미래 버전 파일도 아는 키만 복원).
        val data = KEYS.mapNotNull { k -> (source[k] as? JsonPrimitive)?.takeIf { it.isString }?.let { k to it.content } }.toMap()
        // 빌드는 반드시 JSON 배열 — 깨진 값을 넣으면 목록이 통째로 비어 보인다.
        data[BuildStore.KEY]?.let { b ->
            val builds = try { Json.parseToJsonElement(b) } catch (_: Exception) { fail(BackupError.BuildsCorrupt) }
            if (builds !is JsonArray) fail(BackupError.BuildsCorrupt)
        }
        val exportedAt = (file["exportedAt"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: ""
        return BackupFile(exportedAt, data)
    }

    private fun fail(e: BackupError): Nothing = throw BackupParseException(e)
}

/** `data` = 키 → 저장소 원문. 저장된 적 없는 키는 빠진다(복원할 때 지울 대상). */
data class BackupFile(val exportedAt: String, val data: Map<String, String>)

/** RN이 던지는 오류 문자열과 같은 코드 */
enum class BackupError(val code: String) {
    NotJson("not-json"),
    NotObject("not-object"),
    NotAugmentLab("not-augment-lab"),
    UnsupportedVersion("unsupported-version"),
    NoData("no-data"),
    BuildsCorrupt("builds-corrupt"),
}

class BackupParseException(val error: BackupError) : Exception(error.code)

/**
 * 백업 내보내기·복원·초기화 (RN `src/lib/backup.ts`). 파일 쓰기·공유·파일 선택은 화면(A-33) 몫이다.
 * 빌드는 파일 저장소, 테마·언어는 설정 저장소에 있어 키별로 나눠 쓴다 — 앱 루트의 같은 인스턴스를 넘길 것.
 */
class BackupStorage(
    private val buildFile: KeyValueStore,
    private val settingsStore: KeyValueStore,
    private val builds: BuildStore,
    private val settings: AppSettings,
) {
    private fun storeFor(key: String) = if (key == BuildStore.KEY) buildFile else settingsStore

    /**
     * 지금 데이터를 .alab 텍스트로. 디스크 원문엔 로드 때 걸러진 빌드(아레나·깨진 항목)가 남아 있으므로
     * 같은 규칙(parse → 정렬)으로 정리한 목록을 담는다 — 그래야 복원 뒤 개수가 화면과 맞는다.
     * 화면은 `Backup.fileName(now)`으로 캐시 폴더에 덮어쓴다.
     */
    fun exportText(nowMs: Long = System.currentTimeMillis()): String {
        val data = Backup.KEYS.mapNotNull { k -> storeFor(k).get(k)?.let { k to it } }.toMap().toMutableMap()
        data[BuildStore.KEY]?.let { data[BuildStore.KEY] = Builds.stringify(Builds.sortedDesc(Builds.parse(it))) }
        return Backup.serialize(data, Builds.isoString(nowMs))
    }

    /** 검증된 백업으로 통째로 교체한다. 쓰기 먼저, 지우기 나중 — 중간에 실패해도 빈 저장소로 남지 않는다. */
    fun apply(file: BackupFile) {
        file.data.forEach { (k, v) -> storeFor(k).set(k, v) }
        Backup.KEYS.filter { it !in file.data }.forEach { storeFor(it).remove(it) } // 병합이 아니라 교체
        reloadStores()
    }

    /** 백업 대상 키를 전부 지운다(빌드 + 테마·언어). 이미지 캐시는 건드리지 않는다. */
    fun reset() {
        Backup.KEYS.forEach { storeFor(it).remove(it) }
        reloadStores()
    }

    private fun reloadStores() {
        builds.reload()
        settings.reload()
    }
}
