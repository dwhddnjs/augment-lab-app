package com.augmentlab.core.data

import com.augmentlab.BuildConfig
import com.augmentlab.core.settings.KeyValueStore
import com.augmentlab.core.storage.FileKeyValueStore
import java.io.File
import java.security.MessageDigest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ReleaseFile(val sha256: String, val size: Long, val path: String)

/** `/data/v1/manifest.json` (spec data-release.md §1). 모르는 필드는 무시 */
@Serializable
data class ReleaseManifest(
    val format: Int,
    val releaseId: String,
    val publishedAt: String? = null,
    val patch: String? = null,
    val ddragonVersion: String? = null,
    val files: Map<String, ReleaseFile>,
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** 모양이 틀리면 null */
        fun parse(text: String): ReleaseManifest? = runCatching { json.decodeFromString(serializer(), text) }.getOrNull()
    }
}

fun sha256Hex(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

/**
 * 받아 둔 게임 데이터 릴리스(spec data-release.md §2) — `filesDir/data-release/<releaseId>/`.
 * 부팅은 [load](동기), 받기는 DataUpdater가 [stage] → (프리웜) → [commit]. 지금 화면은 안 바꾸고 다음 콜드 스타트에 적용된다.
 * 상태는 같은 폴더의 작은 파일 저장소(`state/`) — 키 이름은 명세 그대로(`release:*`).
 */
class DataRelease(
    filesDir: File,
    private val appBuild: Int = BuildConfig.VERSION_CODE,
    private val root: File = File(filesDir, "data-release"),
    private val kv: KeyValueStore = FileKeyValueStore(File(root, STATE)),
) {
    /** 이 프로세스가 부팅 때 고른 것(null = 번들). 로케일을 바꿔 다시 읽어도 같은 릴리스 — 실행 중엔 데이터가 안 바뀐다 */
    private var decided = false
    private var pinned: String? = null

    /** §2.4 부팅 때 고르기 — 없거나 못 쓰면 null(→ 번들). 던지지 않는다 */
    fun load(locale: AppLocale): GameData? {
        if (decided) return pinned?.let { id -> runCatching { read(File(root, id), locale) }.getOrNull() }
        decided = true
        val active = get(ACTIVE)
        prune(keep = active) // 지난 실행이 받아 둔 것으로 바뀌었으면 옛 폴더·남은 임시 폴더를 지운다(아무도 안 쓰는 지금)
        active ?: return null
        if (get(APP_BUILD) != appBuild.toString()) {
            // 앱이 업데이트됨 → 새 번들이 이긴다
            drop(active)
            return null
        }
        val boots = get(BOOTS)?.toIntOrNull() ?: 0
        if (boots >= MAX_BOOTS) {
            set(BAD, active)
            drop(active)
            return null
        }
        set(BOOTS, "${boots + 1}")
        return runCatching { read(File(root, active), locale) }
            .onSuccess { pinned = active }
            .getOrElse {
                drop(active)
                null
            }
    }

    /** 앱이 10초 살아 있음 → 크래시 카운터를 푼다 */
    fun markHealthy() = set(BOOTS, "0")

    private fun prune(keep: String?) {
        root.listFiles()?.filter { it.name != STATE && it.name != keep }?.forEach { it.deleteRecursively() }
    }

    /** 이미 받았거나 크래시로 버린 릴리스 */
    fun isKnown(releaseId: String) = releaseId == get(ACTIVE) || releaseId == get(BAD)

    /**
     * §2.3 1~3: 파일을 전부 받아 크기·sha256을 보고 임시 폴더에 쓴 뒤 두 로케일을 디코드해 본다.
     * 하나라도 틀리면 임시 폴더를 지우고 null. [download]는 (경로) → 바이트, 실패하면 던진다. 메인 스레드 밖에서.
     */
    fun stage(manifest: ReleaseManifest, download: (String) -> ByteArray): Staged? {
        if (manifest.format != 1 || !ID.matches(manifest.releaseId) || manifest.releaseId == STATE || isKnown(manifest.releaseId)) return null
        val tmp = File(root, "${manifest.releaseId}.tmp")
        tmp.deleteRecursively()
        return runCatching {
            tmp.mkdirs()
            for ((name, f) in manifest.files) {
                require(NAME.matches(name) && f.path.startsWith("/data/v1/")) { "bad entry $name" }
                val bytes = download(f.path)
                require(bytes.size.toLong() == f.size && sha256Hex(bytes) == f.sha256.lowercase()) { "mismatch $name" }
                File(tmp, name).writeBytes(bytes)
            }
            val data = AppLocale.entries.map { read(tmp, it) }.first()
            Staged(manifest.releaseId, tmp, data)
        }.getOrElse {
            tmp.deleteRecursively()
            null
        }
    }

    /** §2.3 5: 임시 폴더 → `<releaseId>/`(이름 바꾸기) → `release:active`·`release:appBuild`. 실패하면 false */
    fun commit(staged: Staged): Boolean {
        val dest = File(root, staged.releaseId)
        dest.deleteRecursively()
        if (!staged.dir.renameTo(dest)) {
            staged.dir.deleteRecursively()
            return false
        }
        return runCatching {
            set(APP_BUILD, appBuild.toString())
            set(BOOTS, "0")
            set(ACTIVE, staged.releaseId)
        }.isSuccess
    }

    fun get(key: String): String? = runCatching { kv.get(key) }.getOrNull()
    fun set(key: String, value: String) = kv.set(key, value)

    /** 그 릴리스를 버린다 → 번들로 */
    private fun drop(active: String) {
        File(root, active).deleteRecursively()
        runCatching { kv.remove(ACTIVE) }
        runCatching { kv.remove(BOOTS) }
    }

    private fun read(dir: File, locale: AppLocale) = GameData(locale) { File(dir, it).readText() }

    /** 검사를 마친 임시 폴더. [data]는 프리웜 목록용(첫 로케일) */
    class Staged(val releaseId: String, val dir: File, val data: GameData)

    companion object {
        const val ACTIVE = "release:active"
        const val CHECKED_AT = "release:checkedAt"
        const val APP_BUILD = "release:appBuild"
        const val BOOTS = "release:boots"
        const val BAD = "release:bad"
        /** manifest ETag — 304로 끝내려고(명세 밖 보조 키) */
        const val ETAG = "release:etag"
        const val MAX_BOOTS = 2
        private const val STATE = "state"
        /** 네트워크에서 온 이름이 폴더 밖을 가리키지 않게 */
        private val NAME = Regex("""^[a-z0-9][a-z0-9.-]*\.json$""")
        private val ID = Regex("""^[A-Za-z0-9_-]{1,64}$""")
    }
}
