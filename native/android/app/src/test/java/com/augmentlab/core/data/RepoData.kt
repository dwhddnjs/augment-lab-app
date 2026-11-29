package com.augmentlab.core.data

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * 테스트가 저장소의 공용 JSON을 직접 읽는다(앱 빌드의 copyDataJson과 같은 glob: features/<x>/data/<y>.json, lib/version.json).
 * 다른 영역 테스트도 `RepoData.gameData(AppLocale.ko)`를 그대로 쓴다.
 */
object RepoData {
    private val src: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "src/features").isDirectory }.resolve("src")

    /** 파일 이름 → 저장소 경로 */
    private val files: Map<String, File> =
        (src.resolve("features").listFiles()!!.flatMap { it.resolve("data").listFiles()?.toList().orEmpty() } +
            src.resolve("lib/version.json"))
            .filter { it.extension == "json" }
            .associateBy { it.name }

    fun text(name: String): String = files[name]?.readText() ?: error("없는 데이터 파일: $name")

    fun gameData(locale: AppLocale) = GameData(locale, ::text)

    /** 모델을 거치지 않은 원본 JSON — 모델과 독립적으로 다시 계산해 비교할 때 쓴다. */
    fun raw(name: String): JsonElement = Json.parseToJsonElement(text(name))
}
