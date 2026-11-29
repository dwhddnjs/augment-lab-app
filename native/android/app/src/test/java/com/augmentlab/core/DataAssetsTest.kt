package com.augmentlab.core

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

// 골격 확인: 앱에 넣는 공용 JSON이 저장소에 있는지. 모델 디코딩 테스트는 A-02a.
class DataAssetsTest {
    @Test fun sharedDataJsonExists() {
        val src = generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "src/features").isDirectory }.resolve("src")
        val json = src.resolve("features").listFiles()!!.flatMap { it.resolve("data").listFiles()?.toList() ?: emptyList() }
            .filter { it.extension == "json" }
        assertTrue("features/*/data JSON 14개 이상: ${json.size}", json.size >= 14)
        assertTrue(src.resolve("lib/version.json").isFile)
    }
}
