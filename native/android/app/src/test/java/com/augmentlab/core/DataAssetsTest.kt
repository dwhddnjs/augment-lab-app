package com.augmentlab.core

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

// 골격 확인: 앱에 넣는 공용 JSON이 저장소에 있는지. 모델 디코딩 테스트는 A-02a.
class DataAssetsTest {
    @Test fun sharedDataJsonExists() {
        val data = generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "data/version.json").isFile }.resolve("data")
        val json = data.listFiles()!!.filter { it.extension == "json" }
        assertTrue("data/ JSON 15개 이상: ${json.size}", json.size >= 15)
        assertTrue(data.resolve("version.json").isFile)
    }
}
