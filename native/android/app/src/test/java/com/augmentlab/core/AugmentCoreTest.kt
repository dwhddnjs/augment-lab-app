package com.augmentlab.core

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class AugmentCoreTest {
    @Test fun dataJsonIsReachable() {
        // JVM 테스트는 assets를 못 읽으므로 저장소 JSON을 직접 연다(작업 디렉터리 = native/android/app).
        assertTrue(File("../../../src/features/augments/data/augments.ko.json").exists())
        assertTrue(AugmentCore.toString().isNotEmpty())
    }
}
